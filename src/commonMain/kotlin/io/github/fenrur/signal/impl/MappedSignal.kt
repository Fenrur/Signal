package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/**
 * A [io.github.fenrur.signal.Signal] that transforms values using a mapping function, with glitch-free semantics.
 *
 * @param S the type of source values
 * @param R the type of transformed values
 * @param source the source signal
 * @param transform the transformation function
 */
class MappedSignal<S, R>(
    private val source: Signal<S>,
    private val transform: (S) -> R
) : AbstractComputedSignal<R>() {

    override val sources: List<Signal<*>> = listOf(source)

    init { initialize() }

    override fun Calculation<R>.computeValue(): R = transform(read(source))

    override fun toString(): String = "MappedSignal(value=$value, isClosed=$isClosed)"
}
