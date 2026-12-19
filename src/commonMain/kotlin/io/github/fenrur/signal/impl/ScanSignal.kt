package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/**
 * Accumulates observed changes. Between reads without any observers, only the
 * most recent source value is available for the next accumulation step.
 */
class ScanSignal<T, R> internal constructor(
    private val source: Signal<T>,
    private val first: (T) -> R,
    private val accumulator: (R, T) -> R
) : AbstractComputedSignal<R>() {

    constructor(source: Signal<T>, initial: R, accumulator: (R, T) -> R) :
        this(source, first = { accumulator(initial, it) }, accumulator = accumulator)

    internal override val retainsHistory: Boolean get() = true
    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(source)

    init {
        initialize()
    }

    override fun Calculation<R>.computeValue(): R {
        val current = read(source)
        if (!hasPreviousValue) return first(current)
        val previous = previousValue
        return if (current == previousInput(source)) previous else accumulator(previous, current)
    }

    override fun toString(): String = "ScanSignal(isClosed=$isClosed)"
}
