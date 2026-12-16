package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/**
 * Combines 2 signals into one using a transform function.
 */
class CombinedSignal2<A, B, R>(
    private val sa: Signal<A>,
    private val sb: Signal<B>,
    private val transform: (A, B) -> R
) : AbstractComputedSignal<R>() {

    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(sa, sb)

    init { initialize() }

    override fun Calculation<R>.computeValue(): R = transform(read(sa), read(sb))

    override fun toString(): String = "CombinedSignal2(isClosed=$isClosed)"
}

/**
 * Combines 3 signals into one using a transform function.
 */
class CombinedSignal3<A, B, C, R>(
    private val sa: Signal<A>,
    private val sb: Signal<B>,
    private val sc: Signal<C>,
    private val transform: (A, B, C) -> R
) : AbstractComputedSignal<R>() {

    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(sa, sb, sc)

    init { initialize() }

    override fun Calculation<R>.computeValue(): R = transform(read(sa), read(sb), read(sc))

    override fun toString(): String = "CombinedSignal3(isClosed=$isClosed)"
}

/**
 * Combines 4 signals into one using a transform function.
 */
class CombinedSignal4<A, B, C, D, R>(
    private val sa: Signal<A>,
    private val sb: Signal<B>,
    private val sc: Signal<C>,
    private val sd: Signal<D>,
    private val transform: (A, B, C, D) -> R
) : AbstractComputedSignal<R>() {

    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(sa, sb, sc, sd)

    init { initialize() }

    override fun Calculation<R>.computeValue(): R = transform(read(sa), read(sb), read(sc), read(sd))

    override fun toString(): String = "CombinedSignal4(isClosed=$isClosed)"
}

/**
 * Combines 5 signals into one using a transform function.
 */
class CombinedSignal5<A, B, C, D, E, R>(
    private val sa: Signal<A>,
    private val sb: Signal<B>,
    private val sc: Signal<C>,
    private val sd: Signal<D>,
    private val se: Signal<E>,
    private val transform: (A, B, C, D, E) -> R
) : AbstractComputedSignal<R>() {

    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(sa, sb, sc, sd, se)

    init { initialize() }

    override fun Calculation<R>.computeValue(): R = transform(read(sa), read(sb), read(sc), read(sd), read(se))

    override fun toString(): String = "CombinedSignal5(isClosed=$isClosed)"
}

/**
 * Combines 6 signals into one using a transform function.
 */
class CombinedSignal6<A, B, C, D, E, F, R>(
    private val sa: Signal<A>,
    private val sb: Signal<B>,
    private val sc: Signal<C>,
    private val sd: Signal<D>,
    private val se: Signal<E>,
    private val sf: Signal<F>,
    private val transform: (A, B, C, D, E, F) -> R
) : AbstractComputedSignal<R>() {

    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(sa, sb, sc, sd, se, sf)

    init { initialize() }

    override fun Calculation<R>.computeValue(): R = transform(read(sa), read(sb), read(sc), read(sd), read(se), read(sf))

    override fun toString(): String = "CombinedSignal6(isClosed=$isClosed)"
}

/**
 * A constant signal that never changes.
 */
class ConstantSignal<R>(private val constant: R) : AbstractComputedSignal<R>() {
    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = emptyList()

    override fun Calculation<R>.computeValue(): R = constant

    override fun toString(): String = "ConstantSignal(isClosed=$isClosed)"
}
