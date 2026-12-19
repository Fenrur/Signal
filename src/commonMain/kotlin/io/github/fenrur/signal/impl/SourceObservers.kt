package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/** Delivery shared by sources that publish immutable snapshots. A null snapshot means no value yet. */
internal class SourceObservers<T>(
    private val source: Signal<T>,
    onDeferredFailure: () -> Unit = {},
    private val snapshot: () -> Snapshot<T>?
) : CoalescedEffect() {
    val listeners = ListenerList<T>(onDeferredFailure)
    val targets = CopyOnWriteArrayList<DirtyMarkable>()
    val hasObservers: Boolean get() = !listeners.isEmpty || targets.isNotEmpty()

    fun publish() {
        SignalGraph.incrementGlobalVersion()
        batch {
            for (target in targets) target.markDirty()
            if (!listeners.isEmpty) SignalGraph.scheduleEffect(this)
        }
    }

    override fun run() {
        val current = snapshot() ?: return
        if (source.isClosed || listeners.isEmpty) return
        if (SignalGraph.isInBatch() || current !== snapshot()) SignalGraph.scheduleEffect(this)
        else listeners.emit(current)
    }
}
