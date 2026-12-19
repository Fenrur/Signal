package io.github.fenrur.signal.impl

import io.github.fenrur.signal.CloseObservable
import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.SubscribeListener
import io.github.fenrur.signal.UnSubscriber
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicReference

/** Publishes a new immutable value/version pair with a single successful CAS. */
class DefaultMutableSignal<T>(initial: T) : MutableSignal<T>, SourceSignalNode, CloseObservable {
    private val state = AtomicReference(Snapshot(0L, Result.success(initial)))
    private val listeners = ListenerList<T>()
    private val closed = AtomicBoolean(false)
    private val targets = CopyOnWriteArrayList<DirtyMarkable>()

    internal val hasObservers: Boolean get() = !listeners.isEmpty || targets.isNotEmpty()
    internal fun snapshot(): Snapshot<T> = state.load()
    override val version: Long get() = state.load().version
    override val isClosed: Boolean get() = closed.load()

    private val listenerEffect = object : EffectNode {
        private val pending = AtomicBoolean(false)
        override fun markPending(): Boolean = pending.compareAndSet(false, true)

        override fun execute() {
            pending.store(false)
            if (isClosed || listeners.isEmpty) return
            val current = snapshot()
            if (SignalGraph.isInBatch() || current !== snapshot()) SignalGraph.scheduleEffect(this)
            else listeners.emit(current)
        }
    }

    override var value: T
        get() = state.load().result.getOrThrow()
        set(new) = update { new }

    override fun update(transform: (T) -> T) {
        while (!isClosed) {
            val current = state.load()
            val old = current.result.getOrThrow()
            val new = transform(old)
            if (old == new || isClosed) return
            val next = Snapshot(current.version + 1, Result.success(new))
            if (state.compareAndSet(current, next)) {
                SignalGraph.incrementGlobalVersion()
                batch {
                    for (target in targets) target.markDirty()
                    if (!listeners.isEmpty) SignalGraph.scheduleEffect(listenerEffect)
                }
                return
            }
        }
    }

    override fun onClose(listener: () -> Unit): UnSubscriber = listeners.closeListeners.register(listener)

    override fun subscribe(listener: SubscribeListener<T>): UnSubscriber {
        if (isClosed) return {}
        Delegation.targetOf(listener)?.let { target ->
            addTarget(target)
            return { removeTarget(target) }
        }
        val cancel = listeners.subscribe(listener) { if (isClosed) null else snapshot() }
        if (isClosed) cancel()
        return cancel
    }

    override fun addTarget(target: DirtyMarkable) {
        if (isClosed) return
        targets.add(target)
        if (isClosed) targets.remove(target)
    }

    override fun removeTarget(target: DirtyMarkable) {
        targets.remove(target)
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            listeners.clear()
            targets.clear()
        }
    }

    override fun toString(): String = "DefaultMutableSignal(isClosed=$isClosed)"
}
