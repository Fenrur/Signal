package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/** Combines all inputs in order without building or retaining intermediate prefixes. */
internal class CombinedListSignal<T>(signals: List<Signal<T>>) : AbstractComputedSignal<List<T>>() {
    internal override val standardEdges: Boolean get() = true
    override val sources = signals.toList()

    init {
        initialize()
    }

    override fun Calculation<List<T>>.computeValue(): List<T> = List(inputCount) { readAt<T>(it) }
}
