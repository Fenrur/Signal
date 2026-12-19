package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/** Pairs consecutive observed values, starting with the initial value paired with itself. */
class PairwiseSignal<T>(
    private val source: Signal<T>
) : AbstractComputedSignal<Pair<T, T>>() {

    internal override val retainsHistory: Boolean get() = true
    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(source)

    init {
        initialize()
    }

    override fun Calculation<Pair<T, T>>.computeValue(): Pair<T, T> {
        val current = read(source)
        if (!hasPreviousValue) return current to current
        val previous = previousValue
        return if (current == previous.second) previous else previous.second to current
    }

    override fun toString(): String = "PairwiseSignal(isClosed=$isClosed)"
}
