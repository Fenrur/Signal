package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/** Keeps the previous value while [keySelector] returns the same key. */
class DistinctBySignal<T, K>(
    private val source: Signal<T>,
    private val keySelector: (T) -> K
) : AbstractComputedSignal<T>() {

    internal override val retainsHistory: Boolean get() = true
    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(source)

    init {
        initialize()
    }

    override fun Calculation<T>.computeValue(): T {
        val current = read(source)
        val key = keySelector(current)
        return if (hasPreviousValue && key == keySelector(previousValue)) previousValue else current
    }

    override fun toString(): String = "DistinctBySignal(isClosed=$isClosed)"
}
