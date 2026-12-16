package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.SubscribeListener
import io.github.fenrur.signal.UnSubscriber
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicReference

/**
 * Push invalidates observers. Pull captures the inputs once, then publishes
 * their versions, result and accumulator state in one compare-and-set.
 * A failed computation is also a revision, so recovery is always observable.
 */
abstract class AbstractComputedSignal<R> : Signal<R>, ComputedSignalNode {
    protected abstract val sources: List<Signal<*>>
    protected abstract fun Calculation<R>.computeValue(): R

    internal class Input(val signal: Signal<*>, val snapshot: Snapshot<*>) {
        fun matches(other: Input): Boolean =
            signal === other.signal && snapshot.version == other.snapshot.version &&
                (signal is SourceSignalNode || signal is ComputedSignalNode ||
                    snapshot.result == other.snapshot.result)
    }

    internal class Success<T>(val value: T, val inputs: List<Input>)

    /** Values captured for this calculation, including the last successful step. */
    protected class Calculation<T> internal constructor(
        private val inputs: List<Input>,
        private val previous: Success<T>?,
        private val pass: ReadPass
    ) {
        val inputCount: Int get() = inputs.size
        val hasPreviousValue: Boolean get() = previous != null
        val previousValue: T get() = checkNotNull(previous).value

        @Suppress("UNCHECKED_CAST")
        fun <V> readAt(index: Int): V = inputs[index].snapshot.result.getOrThrow() as V

        fun <V> read(source: Signal<V>): V = readAt(inputs.indexOfFirst { it.signal === source })

        /** Read a non-triggering dependency in the same pass as the triggering inputs. */
        internal fun <V> sample(source: Signal<V>): V = pass.read(source).result.getOrThrow()

        @Suppress("UNCHECKED_CAST")
        fun <V> previousInput(source: Signal<V>): V =
            checkNotNull(previous).inputs.first { it.signal === source }.snapshot.result.getOrThrow() as V
    }

    private class Cache<T>(
        val inputs: List<Input>?,
        val output: Snapshot<T>,
        val success: Success<T>?
    )

    private val cache = AtomicReference<Cache<R>?>(null)
    private val listeners = ListenerList<R>()
    private val targets = CopyOnWriteArrayList<DirtyMarkable>()
    private val closed = AtomicBoolean(false)
    private val dirty = AtomicBoolean(false)
    private val connections = AtomicReference<Connections?>(null)

    override val isClosed: Boolean get() = closed.load()
    override val version: Long get() = cache.load()?.output?.version ?: 0L
    override val value: R get() = ReadPass.sample(this).result.getOrThrow()
    override fun validateAndGet(): Any? = ReadPass.sample(this).result.getOrThrow()

    protected fun initialize() {
        ReadPass.sample(this).result.getOrThrow()
    }

    // A sampled signal may give a late subscriber a different initial value.
    // In that case equality must be decided by each listener's own cursor.
    protected open val perListenerEquality: Boolean get() = false
    protected open fun initialValue(result: Result<R>): Result<R> = result

    // Speculative calculations may race or retry. Only the reader that actually
    // publishes a changed value can run the corresponding external action.
    internal open fun afterPublish(value: R) {}

    internal open fun inputs(pass: ReadPass): List<Signal<*>> = sources
    internal open val dependencies: List<Signal<*>> get() = sources

    /** Break references to an old binding and invalidate any read still using it. */
    protected fun invalidateInputs() {
        while (true) {
            val old = cache.load() ?: return
            val output = Snapshot(old.output.version + 1, old.output.result)
            if (cache.compareAndSet(old, Cache(null, output, null))) return
        }
    }

    internal fun evaluate(pass: ReadPass): Snapshot<R> {
        // Clear before reading. An invalidation during compute must schedule
        // a follow-up, and cannot be overwritten by finishing this calculation.
        dirty.store(false)
        val old = cache.load()
        val inputs = inputs(pass).map { Input(it, pass.read(it)) }
        if (old?.inputs != null && old.inputs.size == inputs.size &&
            inputs.indices.all { inputs[it].matches(old.inputs[it]) }
        ) return old.output

        pass.checkStable()
        val result = try {
            Result.success(Calculation(inputs, old?.success, pass).computeValue())
        } catch (retry: ReadPass.Retry) {
            throw retry
        } catch (error: Throwable) {
            Result.failure(error)
        }
        pass.checkStable()
        val output = if (!perListenerEquality && old != null && result == old.output.result) old.output
        else Snapshot((old?.output?.version ?: 0L) + 1, result)
        val success = if (result.isSuccess) Success(result.getOrThrow(), inputs) else old?.success
        val next = Cache(inputs, output, success)
        if (!cache.compareAndSet(old, next)) throw ReadPass.Retry()
        if (result.isSuccess && output !== old?.output) {
            try {
                afterPublish(result.getOrThrow())
            } catch (error: Throwable) {
                val failure = Snapshot<R>(output.version + 1, Result.failure(error))
                if (!cache.compareAndSet(next, Cache(inputs, failure, old?.success))) throw ReadPass.Retry()
                return failure
            }
        }
        return output
    }

    private val listenerEffect = object : EffectNode {
        private val pending = AtomicBoolean(false)
        override fun markPending(): Boolean = pending.compareAndSet(false, true)

        override fun execute() {
            pending.store(false)
            if (isClosed || listeners.isEmpty) return
            val epoch = SignalGraph.globalVersion.load()
            val snapshot = try {
                ReadPass.sample(this@AbstractComputedSignal)
            } catch (error: Throwable) {
                reportError(error)
                return
            }
            if (SignalGraph.isInBatch() || epoch != SignalGraph.globalVersion.load()) {
                SignalGraph.scheduleEffect(this)
            } else {
                listeners.emit(snapshot)
            }
        }
    }

    override fun markDirty() {
        if (!isClosed && dirty.compareAndSet(false, true)) {
            for (target in targets) target.markMaybeDirty()
            if (!listeners.isEmpty) SignalGraph.scheduleEffect(listenerEffect)
        }
    }

    override fun markMaybeDirty() = markDirty()

    // A write conversion or an external signal can fail independently of a
    // change in the input values. Notify once, then validate on the next read.
    protected fun reportError(error: Throwable) {
        while (true) {
            val old = cache.load()
            val failure = Snapshot<R>((old?.output?.version ?: 0L) + 1, Result.failure(error))
            if (cache.compareAndSet(old, Cache(null, failure, old?.success))) {
                listeners.emit(failure)
                return
            }
        }
    }

    private class Connections(val sources: List<Signal<*>>, val remove: List<UnSubscriber>) {
        fun disconnect() = remove.forEach { it() }
    }

    private fun connect(source: Signal<*>): UnSubscriber {
        // A distinct edge for every registration lets a losing CAS undo only
        // its own work, even during concurrent disconnect/reconnect.
        val edge = object : DirtyMarkable {
            override fun markDirty() = this@AbstractComputedSignal.markDirty()
            override fun markMaybeDirty() = this@AbstractComputedSignal.markMaybeDirty()
        }
        return when (source) {
            is SourceSignalNode -> {
                source.addTarget(edge)
                val cancel: UnSubscriber = { source.removeTarget(edge) }
                cancel
            }
            is ComputedSignalNode -> {
                source.addTarget(edge)
                val cancel: UnSubscriber = { source.removeTarget(edge) }
                cancel
            }
            else -> {
                // A public Signal implementation may lack graph internals.
                val first = AtomicBoolean(true)
                source.subscribe { result ->
                    val initial = first.exchange(false)
                    if (result.isFailure) reportError(checkNotNull(result.exceptionOrNull()))
                    else if (!initial) batch { markDirty() }
                }
            }
        }
    }

    /** Reconcile demand and connections without calling outside code under a lock. */
    protected fun reconcile() {
        while (true) {
            val old = connections.load()
            val wanted = if (isClosed || (listeners.isEmpty && targets.isEmpty())) emptyList() else sources
            if (old == null && wanted.isEmpty()) return
            if (old != null && old.sources.size == wanted.size &&
                wanted.indices.all { old.sources[it] === wanted[it] }
            ) return

            val removals = mutableListOf<UnSubscriber>()
            try {
                for (source in wanted) removals.add(connect(source))
            } catch (error: Throwable) {
                removals.forEach { it() }
                throw error
            }
            val next = if (wanted.isEmpty()) null else Connections(wanted, removals)
            if (connections.compareAndSet(old, next)) old?.disconnect() else next?.disconnect()
            // Demand may have changed while connecting or disconnecting.
        }
    }

    override fun addTarget(target: DirtyMarkable) {
        if (isClosed) return
        targets.add(target)
        try {
            if (isClosed) targets.remove(target)
            reconcile()
        } catch (error: Throwable) {
            targets.remove(target)
            throw error
        }
    }

    override fun removeTarget(target: DirtyMarkable) {
        targets.remove(target)
        reconcile()
    }

    override fun subscribe(listener: SubscribeListener<R>): UnSubscriber {
        if (isClosed) return {}
        val cancel = try {
            listeners.subscribe(listener) {
                reconcile()
                if (isClosed) null else {
                    val current = ReadPass.sample(this)
                    Snapshot(current.version, initialValue(current.result))
                }
            }
        } catch (error: Throwable) {
            reconcile()
            throw error
        }
        if (isClosed) cancel()
        return {
            cancel()
            reconcile()
        }
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            listeners.clear()
            targets.clear()
            reconcile()
        }
    }
}
