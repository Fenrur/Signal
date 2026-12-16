package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.SubscribeListener
import io.github.fenrur.signal.UnSubscriber
import kotlin.concurrent.atomics.AtomicBoolean

/** A constant can deliver its initial value without retaining any observers. */
class DefaultSignal<T>(initial: T) : Signal<T>, SourceSignalNode {
    private val closed = AtomicBoolean(false)
    override val value: T = initial
    override val version: Long get() = 1L
    override val isClosed: Boolean get() = closed.load()

    override fun subscribe(listener: SubscribeListener<T>): UnSubscriber {
        if (!isClosed) listener(Result.success(value))
        return {}
    }

    override fun addTarget(target: DirtyMarkable) {}
    override fun removeTarget(target: DirtyMarkable) {}
    override fun close() = closed.store(true)

    override fun toString(): String = "DefaultSignal(value=$value, isClosed=$isClosed)"
}
