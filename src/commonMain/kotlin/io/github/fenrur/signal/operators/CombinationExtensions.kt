@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.impl.*
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/**
 * Represents a tuple of four values.
 */
data class Tuple4<out A, out B, out C, out D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

/**
 * Represents a tuple of five values.
 */
data class Tuple5<out A, out B, out C, out D, out E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

/**
 * Represents a tuple of six values.
 */
data class Tuple6<out A, out B, out C, out D, out E, out F>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
    val sixth: F
)

/**
 * Combines two signals using a transform function.
 */
fun <A, B, R> combine(
    sa: Signal<A>,
    sb: Signal<B>,
    transform: (A, B) -> R
): Signal<R> =
    CombinedSignal2(sa, sb, transform)

/**
 * Combines three signals.
 */
fun <A, B, C, R> combine(
    sa: Signal<A>,
    sb: Signal<B>,
    sc: Signal<C>,
    transform: (A, B, C) -> R
): Signal<R> =
    CombinedSignal3(sa, sb, sc, transform)

/**
 * Combines four signals.
 */
fun <A, B, C, D, R> combine(
    sa: Signal<A>,
    sb: Signal<B>,
    sc: Signal<C>,
    sd: Signal<D>,
    transform: (A, B, C, D) -> R
): Signal<R> =
    CombinedSignal4(sa, sb, sc, sd, transform)

/**
 * Combines five signals.
 */
fun <A, B, C, D, E, R> combine(
    sa: Signal<A>,
    sb: Signal<B>,
    sc: Signal<C>,
    sd: Signal<D>,
    se: Signal<E>,
    transform: (A, B, C, D, E) -> R
): Signal<R> =
    CombinedSignal5(sa, sb, sc, sd, se, transform)

/**
 * Combines six signals.
 */
fun <A, B, C, D, E, F, R> combine(
    sa: Signal<A>,
    sb: Signal<B>,
    sc: Signal<C>,
    sd: Signal<D>,
    se: Signal<E>,
    sf: Signal<F>,
    transform: (A, B, C, D, E, F) -> R
): Signal<R> =
    CombinedSignal6(sa, sb, sc, sd, se, sf, transform)

/**
 * Zips two signals into a Pair.
 */
fun <A, B> zip(
    sa: Signal<A>,
    sb: Signal<B>
): Signal<Pair<A, B>> =
    combine(sa, sb) { a, b -> a to b }

/**
 * Zips three signals into a Triple.
 */
fun <A, B, C> zip(
    sa: Signal<A>,
    sb: Signal<B>,
    sc: Signal<C>
): Signal<Triple<A, B, C>> =
    combine(sa, sb, sc) { a, b, c -> Triple(a, b, c) }

/**
 * Zips four signals into a Tuple4.
 */
fun <A, B, C, D> zip(
    sa: Signal<A>,
    sb: Signal<B>,
    sc: Signal<C>,
    sd: Signal<D>
): Signal<Tuple4<A, B, C, D>> =
    combine(
        sa,
        sb,
        sc,
        sd
    ) { a, b, c, d -> Tuple4(a, b, c, d) }

/**
 * Zips five signals into a Tuple5.
 */
fun <A, B, C, D, E> zip(
    sa: Signal<A>,
    sb: Signal<B>,
    sc: Signal<C>,
    sd: Signal<D>,
    se: Signal<E>
): Signal<Tuple5<A, B, C, D, E>> =
    combine(
        sa,
        sb,
        sc,
        sd,
        se
    ) { a, b, c, d, e -> Tuple5(a, b, c, d, e) }

/**
 * Zips six signals into a Tuple6.
 */
fun <A, B, C, D, E, F> zip(
    sa: Signal<A>,
    sb: Signal<B>,
    sc: Signal<C>,
    sd: Signal<D>,
    se: Signal<E>,
    sf: Signal<F>
): Signal<Tuple6<A, B, C, D, E, F>> =
    combine(
        sa,
        sb,
        sc,
        sd,
        se,
        sf
    ) { a, b, c, d, e, f -> Tuple6(a, b, c, d, e, f) }

/**
 * Combines with latest value from another signal.
 *
 * Only a change to this signal triggers an emission. Explicit reads of
 * [Signal.value] sample both current values without triggering an emission.
 *
 * @param other signal to sample from
 * @param combiner function to combine values
 * @return combined signal
 */
fun <A, B, R> Signal<A>.withLatestFrom(other: Signal<B>, combiner: (A, B) -> R): Signal<R> =
    WithLatestFromSignal(this, other, combiner)

/**
 * Combines with latest value from another signal into a Pair.
 */
fun <A, B> Signal<A>.withLatestFrom(other: Signal<B>): Signal<Pair<A, B>> =
    withLatestFrom(other) { a, b -> a to b }

/**
 * Combines multiple signals into a list signal.
 */
fun <T> combineAll(vararg signals: Signal<T>): Signal<List<T>> =
    CombinedListSignal(signals.asList())
