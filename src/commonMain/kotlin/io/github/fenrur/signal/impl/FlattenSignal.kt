package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal
import kotlin.concurrent.atomics.AtomicReference

/** Tracks the selected signal independently from whether it has a live subscription. */
class FlattenSignal<T>(
    private val source: Signal<Signal<T>>
) : AbstractComputedSignal<T>() {
    internal override val selector: Signal<*> get() = source
    // Desired edges and the connections installed by reconcile() are separate.
    private val wanted = AtomicReference<List<Signal<*>>>(listOf(source))

    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>>
        get() = wanted.load()

    internal override val dependencies: List<Signal<*>>
        get() = listOfNotNull(source, runCatching { source.value }.getOrNull())

    internal override fun inputs(pass: ReadPass): List<Signal<*>> {
        val candidate = pass.read(source).result.getOrNull()
        val selectors = mutableListOf<Signal<*>>()
        val cyclic = candidate != null && dependsOn(candidate, this, selectors, pass)
        val inputs = if (cyclic) listOf(source) else listOfNotNull(source, candidate)
        // Never install the circular edge. A switch of any independent
        // selector on the rejected path can make it safe to reconnect.
        wanted.store(if (cyclic) inputs + selectors.filterNot { dependsOn(it, this) } else inputs)
        reconcile() // Also retry a previously rejected subscription.
        return inputs
    }

    override fun Calculation<T>.computeValue(): T {
        val inner = read(source)
        check(inputCount == 2) { "Circular signal dependency" }
        return read(inner)
    }

    override fun toString(): String = "FlattenSignal(isClosed=$isClosed)"
}
