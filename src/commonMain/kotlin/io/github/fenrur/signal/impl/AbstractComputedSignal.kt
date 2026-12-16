package io.github.fenrur.signal.impl

import io.github.fenrur.signal.CloseObservable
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
abstract class AbstractComputedSignal<R> : Signal<R>, ComputedSignalNode, CloseObservable {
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
        private val previous: Success<T>?
    ) {
        val inputCount: Int get() = inputs.size
        val hasPreviousValue: Boolean get() = previous != null
        val previousValue: T get() = checkNotNull(previous).value

        @Suppress("UNCHECKED_CAST")
        fun <V> readAt(index: Int): V = inputs[index].snapshot.result.getOrThrow() as V

        fun <V> read(source: Signal<V>): V = readAt(inputs.indexOfFirst { it.signal === source })

        @Suppress("UNCHECKED_CAST")
        fun <V> previousInput(source: Signal<V>): V =
            checkNotNull(previous).inputs.first { it.signal === source }.snapshot.result.getOrThrow() as V
    }

    private class Cache<T>(
        val inputs: List<Input>?,
        val output: Snapshot<T>,
        val success: Success<T>?,
        val rejectedWrite: Boolean = false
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

    // Speculative calculations may race or retry. Only the reader that actually
    // publishes a changed value can run the corresponding external action.
    internal open fun afterPublish(value: R) {}

    // Only final built-ins that use the base reconcile and dirty propagation
    // opt in. Other nodes, including custom subclasses, keep virtual dispatch.
    internal open val standardEdges: Boolean get() = false

    // A selector must be sampled before dynamic input resolution.
    internal open val selector: Signal<*>? get() = null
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

    internal fun cachedOutput(): Snapshot<R> = checkNotNull(cache.load()).output

    // One suspended computation per level. Capture the old cache before
    // descending, so a racing publication still causes the whole pass to retry.
    internal inner class Evaluation {
        init { dirty.store(false) }
        private val old = cache.load()

        fun finish(pass: ReadPass, inputs: List<Input>): Snapshot<R> = evaluate(pass, old, inputs)
    }

    private fun evaluate(pass: ReadPass, old: Cache<R>?, inputs: List<Input>): Snapshot<R> {
        if (old?.inputs != null && old.inputs.size == inputs.size &&
            inputs.indices.all { inputs[it].matches(old.inputs[it]) }
        ) return old.output

        pass.checkStable()
        val result = try {
            Result.success(Calculation(inputs, old?.success).computeValue())
        } catch (retry: ReadPass.Retry) {
            throw retry
        } catch (error: Throwable) {
            Result.failure(error)
        }
        pass.checkStable()
        // A rebind can expose a distinct but equal object, even through
        // identity maps. Update the read revision independently of equality.
        // ListenerList and afterPublish still filter equal results.
        val changed = old == null || result != old.output.result
        val output = Snapshot((old?.output?.version ?: 0L) + 1, result)
        val success = if (result.isSuccess) Success(result.getOrThrow(), inputs) else old?.success
        val next = Cache(inputs, output, success)
        if (!cache.compareAndSet(old, next)) throw ReadPass.Retry()
        if (!isClosed && result.isSuccess && changed) {
            try {
                afterPublish(result.getOrThrow())
            } catch (error: Throwable) {
                val failure = Snapshot<R>(output.version + 1, Result.failure(error))
                if (!cache.compareAndSet(next, Cache(inputs, failure, old?.success))) throw ReadPass.Retry()
                // A concurrent reader may have subscribed or cached the successful
                // revision while the action was still running. Invalidate it too.
                SignalGraph.incrementGlobalVersion()
                batch { markDirty() }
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
                // Validation itself failed (e.g. connecting a dynamic source).
                // This effect already runs on the notification queue.
                listeners.emit(storeFailure(error, rejectedWrite = false))
                return
            }
            if (SignalGraph.isInBatch() || epoch != SignalGraph.globalVersion.load()) {
                SignalGraph.scheduleEffect(this)
            } else {
                listeners.emit(snapshot)
            }
        }
    }

    override fun markDirty() = propagate(this)

    override fun markMaybeDirty() = markDirty()

    private fun storeFailure(error: Throwable, rejectedWrite: Boolean): Snapshot<R> {
        while (true) {
            val old = cache.load()
            val failure = Snapshot<R>((old?.output?.version ?: 0L) + 1, Result.failure(error))
            // The previous cache may predate a write in this very batch, or
            // the projection may never have been read. Pin the failure to the
            // actual inputs at rejection so only a later revision recovers it.
            val inputs = if (rejectedWrite) ReadPass.capture {
                sources.map { Input(it, read(it)) }
            } else null
            if (cache.compareAndSet(old, Cache(inputs, failure, old?.success, rejectedWrite))) {
                SignalGraph.incrementGlobalVersion()
                return failure
            }
        }
    }

    // A failed conversion is a revision of this view, independent of its source.
    // Deliver via the graph so descendants and batches obey the same rules.
    protected fun reportError(error: Throwable) {
        storeFailure(error, rejectedWrite = true)
        batch { markDirty() }
    }

    // A valid write may leave the source equal (and therefore silent).
    internal fun recoverWrite() {
        while (true) {
            val old = cache.load() ?: return
            if (!old.rejectedWrite) return
            if (cache.compareAndSet(old, Cache(null, old.output, old.success))) {
                SignalGraph.incrementGlobalVersion()
                batch { markDirty() }
                return
            }
        }
    }

    private class Removal(val upstream: AbstractComputedSignal<*>?, val cancel: UnSubscriber)
    private class Connections(val sources: List<Signal<*>>, val remove: List<Removal>)

    private class Edge(val owner: AbstractComputedSignal<*>, val current: () -> Boolean) : DirtyMarkable {
        override fun markDirty() {
            if (current()) owner.markDirty()
        }

        override fun markMaybeDirty() {
            if (current()) owner.markMaybeDirty()
        }
    }

    internal val hasDemand: Boolean get() = !listeners.isEmpty || targets.isNotEmpty()

    internal fun connect(source: Signal<*>, isCurrent: () -> Boolean = { true }): UnSubscriber {
        // A distinct edge for every registration lets a losing CAS undo only
        // its own work, even during concurrent disconnect/reconnect.
        val edge = Edge(this, isCurrent)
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
                // A failure is an input revision too. Pull it via value so
                // every dependent sees the same failure and can recover.
                source.subscribe {
                    val initial = first.exchange(false)
                    if (!initial && isCurrent()) batch { markDirty() }
                }
            }
        }
    }

    /** Reconcile demand and connections without calling outside code under a lock. */
    protected open fun reconcile() = reconcileGraph(this)

    private companion object {
        // Kotlin's trampoline keeps built-in chains off the call stack. At other
        // edges preserve virtual dispatch, e.g. withLatestFrom's trigger.
        val propagate = DeepRecursiveFunction<AbstractComputedSignal<*>, Unit> { node ->
            if (!node.isClosed && node.dirty.compareAndSet(false, true)) {
                for (target in node.targets) {
                    if (target is Edge && target.owner.standardEdges) {
                        if (target.current()) callRecursive(target.owner)
                    } else target.markMaybeDirty()
                }
                if (!node.listeners.isEmpty) SignalGraph.scheduleEffect(node.listenerEffect)
            }
        }

        val reconcileGraph = DeepRecursiveFunction<AbstractComputedSignal<*>, Unit> { node ->
            while (true) {
                val old = node.connections.load()
                val wanted = if (node.isClosed || !node.hasDemand) emptyList() else node.sources
                if (old == null && wanted.isEmpty()) break
                if (old != null && old.sources.size == wanted.size &&
                    wanted.indices.all { old.sources[it] === wanted[it] }
                ) break

                val prepared = mutableListOf<Removal>()
                var failure: Throwable? = null
                try {
                    for (source in wanted) {
                        if (source is AbstractComputedSignal<*> && source.standardEdges) {
                            // Stage the edge before descending so rollback is
                            // also stack-safe if a distant subscription fails.
                            val upstream: AbstractComputedSignal<*> = source
                            val edge = Edge(node) { true }
                            upstream.targets.add(edge)
                            prepared.add(Removal(upstream) { upstream.targets.remove(edge) })
                            if (upstream.isClosed) upstream.targets.remove(edge)
                            callRecursive(upstream)
                        } else prepared.add(Removal(null, node.connect(source)))
                    }
                } catch (error: Throwable) {
                    failure = error
                }
                val next = if (wanted.isEmpty()) null else Connections(wanted, prepared)
                val remove = if (failure == null && node.connections.compareAndSet(old, next)) {
                    old?.remove.orEmpty()
                } else prepared
                for (removal in remove) {
                    try {
                        removal.cancel()
                        removal.upstream?.let { callRecursive(it) }
                    } catch (error: Throwable) {
                        if (failure == null) failure = error else if (error !== failure) failure.addSuppressed(error)
                    }
                }
                failure?.let { throw it }
                // Demand may have changed while connecting or disconnecting.
            }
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

    override fun onClose(listener: () -> Unit): UnSubscriber = listeners.closeListeners.register(listener)

    override fun subscribe(listener: SubscribeListener<R>): UnSubscriber {
        if (isClosed) return {}
        val cancel = try {
            listeners.subscribe(listener) {
                reconcile()
                if (isClosed) null else ReadPass.sample(this)
            }
        } catch (error: Throwable) {
            disposeAll(listOf(::reconcile), error)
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
