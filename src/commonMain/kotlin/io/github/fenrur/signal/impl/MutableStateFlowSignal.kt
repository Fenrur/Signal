package io.github.fenrur.signal.impl

import io.github.fenrur.signal.CloseObservable
import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.SubscribeListener
import io.github.fenrur.signal.UnSubscriber
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A writable view of [stateFlow]. Updates compare against the backing flow,
 * including external writes that its collector has not yet observed.
 * Local writes publish synchronously through the same relay as the collector.
 */
class MutableStateFlowSignal<T>(
    private val stateFlow: MutableStateFlow<T>,
    scope: CoroutineScope
) : MutableSignal<T>, SourceSignalNode, CloseObservable {
    private val signal = StateFlowSignal(stateFlow, scope)

    internal fun snapshot(): Snapshot<T> = signal.snapshot()
    override val version: Long get() = signal.version
    override val isClosed: Boolean get() = signal.isClosed

    override var value: T
        get() = signal.value
        set(newValue) = update { newValue }

    override fun update(transform: (T) -> T) {
        while (!isClosed) {
            val current = stateFlow.value
            val next = transform(current)
            if (isClosed) return

            // compareAndSet can resume an unconfined collector on this thread.
            // Finish publishing before notifying listeners, whichever path wins.
            val committed = batch {
                if (!stateFlow.compareAndSet(current, next)) return@batch false
                signal.refresh()
                true
            }
            if (committed) return
        }
    }

    override fun onClose(listener: () -> Unit): UnSubscriber = signal.onClose(listener)

    override fun subscribe(listener: SubscribeListener<T>): UnSubscriber = signal.subscribe(listener)
    override fun addTarget(target: DirtyMarkable) = signal.addTarget(target)
    override fun removeTarget(target: DirtyMarkable) = signal.removeTarget(target)
    override fun close() = signal.close()

    override fun toString(): String = "MutableStateFlowSignal(isClosed=$isClosed)"
}
