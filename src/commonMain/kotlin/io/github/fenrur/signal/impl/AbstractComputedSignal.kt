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
                    snapshot.result.sameResult(other.snapshot.result))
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
        val rejectedWrite: Boolean = false,
        val validationFailure: Boolean = false,
        val deferredSample: Boolean = false
    )

    private val cache = AtomicReference<Cache<R>?>(null)
    private val listeners = ListenerList<R>()
    private val targets = CopyOnWriteArrayList<DirtyMarkable>()
    private val closed = AtomicBoolean(false)
    private val dirty = AtomicBoolean(false)
    private val connections = AtomicReference<Connections?>(null)

    override val isClosed: Boolean get() = closed.load()
    override val version: Long get() = cache.load()?.output?.version ?: 0L
    override val value: R get() = Delegation.unwrap(ReadPass.sample(this))
    override fun validateAndGet(): Any? = ReadPass.sample(this).result.getOrThrow()

    protected fun initialize() {
        ReadPass.sample(this).result.getOrThrow()
    }

    // Speculative calculations may race or retry. Only the reader that actually
    // publishes a changed value can run the corresponding external action.
    internal open fun afterPublish(value: R) {}

    // Built-ins opt in separately for dirty propagation and edge management.
    // Custom subclasses keep virtual dispatch for both operations.
    internal open val standardEdges: Boolean get() = false
    internal open val iterativeConnections: Boolean get() = standardEdges
    internal open fun onIdle() {}
    internal open val retainsHistory: Boolean get() = false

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
        private val invalidated = dirty.exchange(false)
        private val old = cache.load()

        // All effects for this invalidation share a failed connection attempt.
        // An explicit read or a new invalidation may try the connection again.
        fun pendingFailure(): Snapshot<R>? =
            if (!invalidated && old?.validationFailure == true) old.output else null

        fun fail(pass: ReadPass, error: Throwable): Snapshot<R> {
            pass.checkStable()
            val failure = Snapshot<R>((old?.output?.version ?: 0L) + 1, Result.failure(error))
            val next = Cache(null, failure, old?.success, validationFailure = true)
            if (!cache.compareAndSet(old, next)) throw ReadPass.Retry()
            SignalGraph.incrementGlobalVersion()
            return failure
        }

        fun finish(pass: ReadPass, inputs: List<Input>): Snapshot<R> = evaluate(pass, old, inputs)
    }

    private fun evaluate(pass: ReadPass, old: Cache<R>?, inputs: List<Input>): Snapshot<R> {
        if (old?.inputs != null && (!old.deferredSample || pass.notifying) &&
            old.inputs.size == inputs.size && inputs.indices.all { inputs[it].matches(old.inputs[it]) }
        ) return old.output

        pass.checkStable()
        val revision = (old?.output?.version ?: 0L) + 1
        var trigger = NotificationTrigger.of(this, inputs)
        // Stateful operators are observers too. A speculative notification
        // must not run user effects or add a silent sample to an accumulator.
        // An explicit read can still request the latest secondary afterwards.
        if (retainsHistory && pass.notifying && trigger != null && old?.output?.trigger != null) {
            val progress = trigger.advance(old.output.trigger, recheck = false)
            trigger = progress.trigger
            if (!progress.changed) {
                val held = Snapshot(revision, old.output.result, trigger, stateful = true)
                val deferred = Cache(inputs, held, old.success, deferredSample = true)
                if (!cache.compareAndSet(old, deferred)) throw ReadPass.Retry()
                return held
            }
        }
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
        val changed = old == null || !result.sameResult(old.output.result)
        val stateful = retainsHistory || inputs.any { it.snapshot.stateful }
        val output = Snapshot(revision, result, trigger, stateful)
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
        // An explicit read may have just retried a refused subscription.
        // Its new inner signal can be constant, with no future invalidation.
        if (old?.validationFailure == true && hasDemand && result.isSuccess) {
            batch { markDirty() }
        }
        return output
    }

    private val listenerEffect = object : EffectNode {
        private val pending = AtomicBoolean(false)
        override fun markPending(): Boolean = pending.compareAndSet(false, true)

        override fun execute() {
            pending.store(false)
            if (isClosed || listeners.isEmpty) return
            val snapshot = ReadPass.forDelivery(this@AbstractComputedSignal)
            if (snapshot == null) {
                SignalGraph.scheduleEffect(this)
            } else {
                listeners.emit(snapshot)
            }
        }
    }

    private val captureStep = object : EffectNode {
        override fun markPending() = true

        override fun execute() {
            if (isClosed || listeners.isEmpty) return
            val step = ReadPass.forDelivery(this@AbstractComputedSignal)
            if (step == null) {
                SignalGraph.scheduleEffect(listenerEffect)
                return
            }
            SignalGraph.scheduleEffect(object : EffectNode {
                override fun markPending() = true
                override fun execute() {
                    if (!isClosed) listeners.emit(step)
                }
            })
        }
    }

    private fun scheduleDelivery() {
        if (cache.load()?.output?.stateful == true && graphContext.stage(captureStep)) return
        SignalGraph.scheduleEffect(listenerEffect)
    }

    override fun markDirty() = propagate(this)

    override fun markMaybeDirty() = markDirty()

    internal fun storeFailure(error: Throwable, rejectedWrite: Boolean = false): Snapshot<R> {
        while (true) {
            val old = cache.load()
            val failure = Snapshot<R>((old?.output?.version ?: 0L) + 1, Result.failure(error))
            // The previous cache may predate a write in this very batch, or
            // the projection may never have been read. Pin the failure to the
            // actual inputs at rejection so only a later revision recovers it.
            val inputs = if (rejectedWrite) ReadPass.capture {
                sources.map { Input(it, read(it)) }
            } else null
            val next = Cache(inputs, failure, old?.success, rejectedWrite, validationFailure = !rejectedWrite)
            if (cache.compareAndSet(old, next)) {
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

    internal class Removal(val upstream: AbstractComputedSignal<*>?, val cancel: UnSubscriber) {
        fun dispose() {
            cancel()
            upstream?.reconcile()
        }
    }

    // Prepare edges before publishing them. On success release the displaced
    // edges, on a lost race release only this attempt's registrations.
    internal class ConnectionPlan(
        val sources: List<Signal<*>>,
        val current: () -> Boolean = { true },
        val install: (List<Removal>) -> List<Removal>
    )

    internal open fun connectionPlan(): ConnectionPlan? = connectionPlan(null)

    // Dynamic edges are chosen only by a fresh validation pass. An ordinary
    // change of demand keeps the installed selection until the last removal.
    internal open fun onDemand(installed: List<Signal<*>>?): List<Signal<*>> = sources

    private fun connectionPlan(selection: List<Signal<*>>?): ConnectionPlan? {
        val old = connections.load()
        val wanted = if (isClosed || !hasDemand) emptyList() else selection ?: onDemand(old?.sources)
        if (old == null && wanted.isEmpty()) return null
        if (old != null && old.sources.size == wanted.size &&
            wanted.indices.all { old.sources[it] === wanted[it] }
        ) return null
        // Keep the selector attached while staging a new inner signal.
        var keep = 0
        if (old != null) {
            while (keep < minOf(old.sources.size, wanted.size) && old.sources[keep] === wanted[keep]) keep++
        }
        val existing = old?.remove.orEmpty()
        return ConnectionPlan(wanted.drop(keep)) { prepared ->
            val next = if (wanted.isEmpty()) null else Connections(wanted, existing.take(keep) + prepared)
            if (connections.compareAndSet(old, next)) existing.drop(keep) else prepared
        }
    }

    internal fun reconcileSelection(selection: List<Signal<*>>, restore: EffectNode) {
        val plan = connectionPlan(selection) ?: return
        val inBatch = SignalGraph.isInBatch()
        // During a temporary read, retain the previous live route so writes
        // to it still invalidate observers if the selector makes a round trip.
        // A new subscription without an inner edge still connects immediately.
        if (!inBatch || (connections.load()?.sources?.size ?: 0) <= 1) reconcileGraph(plan)
        if (inBatch) SignalGraph.scheduleEffect(restore)
    }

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

    // Rebinding uses the same edge representation as the iterative walk.
    internal fun connect(source: Signal<*>, isCurrent: () -> Boolean): Removal {
        val edge = prepare(source, isCurrent)
        try {
            edge.upstream?.reconcile()
        } catch (failure: Throwable) {
            disposeAll(listOf(edge::dispose), failure)
        }
        return edge
    }

    private fun prepare(source: Signal<*>, isCurrent: () -> Boolean): Removal {
        // A distinct edge for every registration lets a losing CAS undo only
        // its own work, even during concurrent disconnect/reconnect.
        val edge = Edge(this, isCurrent)
        if (source is AbstractComputedSignal<*> && source.iterativeConnections) {
            source.targets.add(edge)
            if (source.isClosed) source.targets.remove(edge)
            return Removal(source) { source.targets.remove(edge) }
        }
        val remove = when (source) {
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
                // The initial pull follows registration. It covers callbacks
                // during subscribe(), but a deferred first callback is a change.
                val registered = AtomicBoolean(false)
                val cancel = Delegation.subscribe(source, edge) {
                    if (registered.load() && isCurrent()) batch { markDirty() }
                }
                registered.store(true)
                cancel
            }
        }
        return Removal(null, remove)
    }

    /** Reconcile demand and connections without calling outside code under a lock. */
    protected open fun reconcile() = reconcileGraph()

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
                if (!node.listeners.isEmpty) node.scheduleDelivery()
            }
        }
    }

    private fun reconcileGraph(initial: ConnectionPlan? = null) {
        // The traversal owns its active path. Concurrent traversals can still
        // compete for a connection, but cannot recurse through an unfinished plan.
        val active = mutableSetOf<SignalKey>()
        val walk = DeepRecursiveFunction<AbstractComputedSignal<*>, Unit> { node ->
            val key = SignalKey(node)
            check(active.add(key)) { "Circular signal dependency" }
            try {
                var plan = if (node === this@AbstractComputedSignal && initial != null) initial else node.connectionPlan()
                while (plan != null) {
                    val prepared = mutableListOf<Removal>()
                    var failure: Throwable? = null
                    try {
                        for (source in plan.sources) {
                            val edge = node.prepare(source, plan.current)
                            // Stage before descending so rollback is stack-safe too.
                            prepared.add(edge)
                            edge.upstream?.let { callRecursive(it) }
                        }
                    } catch (error: Throwable) {
                        failure = error
                    }
                    val remove = if (failure == null) plan.install(prepared) else prepared
                    for (removal in remove) {
                        try {
                            removal.cancel()
                            removal.upstream?.let { if (SignalKey(it) !in active) callRecursive(it) }
                        } catch (error: Throwable) {
                            if (failure == null) failure = error else if (error !== failure) failure.addSuppressed(error)
                        }
                    }
                    failure?.let { throw it }
                    // Demand may have changed while connecting or disconnecting.
                    plan = node.connectionPlan()
                }
                if (!node.hasDemand) node.onIdle()
            } finally {
                active.remove(key)
            }
        }
        walk(this)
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
        Delegation.targetOf(listener)?.let { target ->
            addTarget(target)
            return { removeTarget(target) }
        }
        val cancel = try {
            listeners.subscribe(listener) { entry ->
                reconcile()
                if (isClosed) null else ReadPass.observe(this, entry::isActive, entry::offer)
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
