package io.github.fenrur.signal.impl

import io.github.fenrur.signal.CloseObservable
import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.SubscribeListener
import io.github.fenrur.signal.UnSubscriber
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.concurrent.atomics.AtomicReference

/**
 * A read-only view of [stateFlow]. Reads see the latest state even when there
 * is no collector or the dispatcher has not resumed it yet. While observed,
 * one coroutine in [scope] also pushes external changes through the graph.
 */
class StateFlowSignal<T>(
    private val stateFlow: StateFlow<T>,
    private val scope: CoroutineScope
) : Signal<T>, SourceSignalNode, CloseObservable {
    private val relay = DefaultMutableSignal(stateFlow.value)
    private val collector = AtomicReference<Job?>(null)
    private val sampleFlow: (T) -> T = { stateFlow.value }

    // Reads, collection and writes all publish through the same versioned source.
    // Sample inside the CAS loop so a delayed collector cannot replay an old value.
    internal fun refresh() {
        relay.update(sampleFlow)
    }

    internal fun snapshot(): Snapshot<T> {
        refresh()
        return relay.snapshot()
    }

    override val value: T get() = snapshot().result.getOrThrow()
    override val version: Long get() = snapshot().version
    override val isClosed: Boolean get() = relay.isClosed

    override fun onClose(listener: () -> Unit): UnSubscriber = relay.onClose(listener)

    override fun subscribe(listener: SubscribeListener<T>): UnSubscriber {
        refresh()
        val unsubscribe = try {
            relay.subscribe(listener)
        } finally {
            // The initial callback can remove another listener before throwing.
            reconcileCollector()
        }
        return {
            unsubscribe()
            reconcileCollector()
        }
    }

    override fun addTarget(target: DirtyMarkable) {
        relay.addTarget(target)
        reconcileCollector()
    }

    override fun removeTarget(target: DirtyMarkable) {
        relay.removeTarget(target)
        reconcileCollector()
    }

    override fun close() {
        relay.close()
        reconcileCollector()
    }

    private fun reconcileCollector() {
        // Publish the job before starting it. A synchronous first emission can
        // remove the last observer or close the signal from inside a callback.
        while (true) {
            val current = collector.load()
            if (isClosed || !relay.hasObservers) {
                if (current == null) return
                if (collector.compareAndSet(current, null)) current.cancel()
            } else {
                if (current != null) return
                val next = scope.launch(start = CoroutineStart.LAZY) {
                    stateFlow.collect { refresh() }
                }
                if (collector.compareAndSet(null, next)) next.start() else next.cancel()
            }
            // Demand may have changed while we started or cancelled the job.
        }
    }

    override fun toString(): String = "StateFlowSignal(isClosed=$isClosed)"
}
