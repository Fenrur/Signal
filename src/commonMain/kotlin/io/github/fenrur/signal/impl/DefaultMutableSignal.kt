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
    private val closed = AtomicBoolean(false)
    private val observers = SourceObservers(this) { snapshot() }

    internal val hasObservers: Boolean get() = observers.hasObservers
    internal fun snapshot(): Snapshot<T> = state.load()
    override val version: Long get() = state.load().version
    override val isClosed: Boolean get() = closed.load()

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
                observers.publish()
                return
            }
        }
    }

    override fun onClose(listener: () -> Unit): UnSubscriber = observers.listeners.closeListeners.register(listener)

    override fun subscribe(listener: SubscribeListener<T>): UnSubscriber {
        if (isClosed) return {}
        Delegation.targetOf(listener)?.let { target ->
            addTarget(target)
            return { removeTarget(target) }
        }
        val cancel = observers.listeners.subscribe(listener) { if (isClosed) null else snapshot() }
        if (isClosed) cancel()
        return cancel
    }

    override fun addTarget(target: DirtyMarkable) {
        if (isClosed) return
        observers.targets.add(target)
        if (isClosed) observers.targets.remove(target)
    }

    override fun removeTarget(target: DirtyMarkable) {
        observers.targets.remove(target)
    }

    override fun close() {
        if (closed.compareAndSet(false, true)) {
            observers.listeners.clear()
            observers.targets.clear()
        }
    }

    override fun toString(): String = "DefaultMutableSignal(isClosed=$isClosed)"
}
