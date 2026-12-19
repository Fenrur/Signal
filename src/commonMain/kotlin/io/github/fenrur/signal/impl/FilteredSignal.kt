package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/**
 * Starts with the source value and keeps the last accepted value thereafter.
 * The initial value is a seed even when it does not match [predicate].
 */
class FilteredSignal<T>(
    private val source: Signal<T>,
    private val predicate: (T) -> Boolean
) : AbstractComputedSignal<T>() {

    internal override val retainsHistory: Boolean get() = true
    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(source)

    init {
        initialize()
    }

    override fun Calculation<T>.computeValue(): T {
        val current = read(source)
        return if (!hasPreviousValue || predicate(current)) current else previousValue
    }

    override fun toString(): String = "FilteredSignal(isClosed=$isClosed)"
}
