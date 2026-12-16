package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal
import kotlin.concurrent.atomics.AtomicReference

/** Tracks the selected signal independently from whether it has a live subscription. */
class FlattenSignal<T>(
    private val source: Signal<Signal<T>>
) : AbstractComputedSignal<T>() {
    private val selected = AtomicReference<Signal<T>?>(null)

    override val sources: List<Signal<*>>
        get() = listOfNotNull(source, selected.load())

    internal override val dependencies: List<Signal<*>>
        get() = listOfNotNull(source, runCatching { source.value }.getOrNull())

    internal override fun inputs(pass: ReadPass): List<Signal<*>> {
        val candidate = pass.read(source).result.getOrNull()
        val inner = candidate?.takeUnless { it !== selected.load() && dependsOn(it, this) }
        if (inner !== selected.load()) {
            selected.store(inner)
            reconcile()
        }
        return listOfNotNull(source, inner)
    }

    override fun Calculation<T>.computeValue(): T {
        val inner = read(source)
        check(inputCount == 2) { "Circular signal dependency" }
        return read(inner)
    }

    override fun toString(): String = "FlattenSignal(value=$value, isClosed=$isClosed)"
}
