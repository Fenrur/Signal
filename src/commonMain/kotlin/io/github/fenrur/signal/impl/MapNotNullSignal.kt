package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/**
 * Keeps the most recent non-null result of [transform].
 *
 * @throws IllegalStateException if the initial transformation returns null
 */
class MapNotNullSignal<S, R : Any>(
    private val source: Signal<S>,
    private val transform: (S) -> R?
) : AbstractComputedSignal<R>() {

    internal override val retainsHistory: Boolean get() = true
    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(source)

    init {
        initialize()
    }

    override fun Calculation<R>.computeValue(): R {
        val transformed = transform(read(source))
        if (transformed != null) return transformed
        check(hasPreviousValue) { "mapNotNull requires initial value to transform to non-null" }
        return previousValue
    }

    override fun toString(): String = "MapNotNullSignal(isClosed=$isClosed)"
}
