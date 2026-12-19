package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicReference

/**
 * Subscribe to the primary alone, but validate both inputs for every read.
 * In particular, a subscription made partway through a batch must not consume
 * the pending primary change or freeze its sample of the secondary.
 */
class WithLatestFromSignal<A, B, R>(
    private val source: Signal<A>,
    private val other: Signal<B>,
    private val combiner: (A, B) -> R
) : AbstractComputedSignal<R>() {
    override val sources: List<Signal<*>> = listOf(source)
    internal override val selector: Signal<*> get() = source
    internal override val dependencies: List<Signal<*>> = listOf(source, other)
    private val lastTrigger = AtomicReference<Snapshot<A>?>(null)

    // Upstream invalidation can be speculative (e.g. a map to parity).
    // Only propagate to observers and descendants after the primary changes.
    private val trigger = object : EffectNode {
        private val pending = AtomicBoolean(false)
        override fun markPending() = pending.compareAndSet(false, true)

        override fun execute() {
            pending.store(false)
            if (!hasDemand || isClosed) return
            val current = ReadPass.notification(source)
            val previous = lastTrigger.exchange(current)
            // A nested sampler can have distinct baselines per listener.
            // Only a primary without sampling can be filtered globally.
            if (previous == null || previous.trigger != null || current.trigger != null ||
                !previous.result.sameResult(current.result)
            ) notifyDependents()
        }
    }

    init { initialize() }

    internal override fun inputs(pass: ReadPass): List<Signal<*>> {
        if (hasDemand && lastTrigger.load() == null) lastTrigger.compareAndSet(null, pass.read(source))
        return dependencies
    }

    internal override val iterativeConnections: Boolean get() = true

    internal override fun onIdle() {
        lastTrigger.store(null)
    }

    override fun markDirty() {
        if (hasDemand && !isClosed && !graphContext.stage(trigger)) SignalGraph.scheduleEffect(trigger)
    }

    private fun notifyDependents() = super.markDirty()

    override fun Calculation<R>.computeValue(): R = combiner(read(source), read(other))

    override fun toString(): String = "WithLatestFromSignal(isClosed=$isClosed)"
}
