package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal
import kotlin.concurrent.atomics.AtomicBoolean

/** Tracks the selected signal independently from whether it has a live subscription. */
class FlattenSignal<T>(
    private val source: Signal<Signal<T>>
) : AbstractComputedSignal<T>() {
    internal override val selector: Signal<*> get() = source
    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(source)

    // The first registration only opens the selector. A read while idle
    // must never turn a historical selection into a subscription.
    internal override fun onDemand(installed: List<Signal<*>>?) = installed ?: sources

    private val restoreSelection = object : EffectNode {
        private val pending = AtomicBoolean(false)
        override fun markPending() = pending.compareAndSet(false, true)

        override fun execute() {
            pending.store(false)
            if (hasDemand && !isClosed) ReadPass.notification(this@FlattenSignal)
        }
    }

    internal override fun inputs(pass: ReadPass): List<Signal<*>> {
        // A failed selector has not chosen a replacement. Keep its last
        // live edge until a successful selection can be staged.
        val candidate = pass.read(source).result.getOrNull() ?: return sources
        val selectors = mutableListOf<Signal<*>>()
        val cyclic = dependsOn(candidate, this, selectors, pass)
        val inputs = if (cyclic) listOf(source) else listOf(source, candidate)
        // Never install the circular edge. A switch of any independent
        // selector on the rejected path can make it safe to reconnect.
        val selected = if (cyclic) inputs + selectors.filterNot { dependsOn(it, this, pass = pass) } else inputs
        pass.checkStable()
        // The primary may suppress its round trip. Revalidate the final route
        // independently of whether that primary sends a notification.
        if (hasDemand) reconcileSelection(selected, restoreSelection)
        else pass.sampledWhileIdle(this)
        return inputs
    }

    override fun Calculation<T>.computeValue(): T {
        val inner = read(source)
        check(inputCount == 2) { "Circular signal dependency" }
        return read(inner)
    }

    override fun toString(): String = "FlattenSignal(isClosed=$isClosed)"
}
