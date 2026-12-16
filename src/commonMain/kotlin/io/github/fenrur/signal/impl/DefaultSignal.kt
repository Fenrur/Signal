package io.github.fenrur.signal.impl

import io.github.fenrur.signal.CloseObservable
import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.SubscribeListener
import io.github.fenrur.signal.UnSubscriber
import kotlin.concurrent.atomics.AtomicBoolean

/** A constant never needs to retain value listeners. */
class DefaultSignal<T>(initial: T) : Signal<T>, SourceSignalNode, CloseObservable {
    private val closed = AtomicBoolean(false)
    private val closeListeners = CloseListeners()
    override fun onClose(listener: () -> Unit) = closeListeners.register(listener)
    override val value: T = initial
    override val version: Long get() = 1L
    override val isClosed: Boolean get() = closed.load()

    override fun subscribe(listener: SubscribeListener<T>): UnSubscriber {
        if (!isClosed) listener(Result.success(value))
        return {}
    }

    override fun addTarget(target: DirtyMarkable) {}
    override fun removeTarget(target: DirtyMarkable) {}
    override fun close() {
        if (closed.compareAndSet(false, true)) closeListeners.finish()
    }

    override fun toString(): String = "DefaultSignal(isClosed=$isClosed)"
}
