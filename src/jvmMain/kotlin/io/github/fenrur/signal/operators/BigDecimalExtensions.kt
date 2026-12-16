@file:JvmName("BigDecimalSignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import java.math.BigDecimal
import java.math.RoundingMode

operator fun Signal<BigDecimal>.plus(other: Signal<BigDecimal>): Signal<BigDecimal> =
    combine(this, other) { a, b -> a + b }

operator fun Signal<BigDecimal>.plus(other: BigDecimal): Signal<BigDecimal> = map { it + other }

operator fun Signal<BigDecimal>.minus(other: Signal<BigDecimal>): Signal<BigDecimal> =
    combine(this, other) { a, b -> a - b }

operator fun Signal<BigDecimal>.minus(other: BigDecimal): Signal<BigDecimal> = map { it - other }

operator fun Signal<BigDecimal>.times(other: Signal<BigDecimal>): Signal<BigDecimal> =
    combine(this, other) { a, b -> a * b }

operator fun Signal<BigDecimal>.times(other: BigDecimal): Signal<BigDecimal> = map { it * other }

/** Uses Kotlin's BigDecimal division (dividend scale, HALF_EVEN). See [divide] for explicit rounding. */
operator fun Signal<BigDecimal>.div(other: Signal<BigDecimal>): Signal<BigDecimal> =
    combine(this, other) { a, b -> a / b }

operator fun Signal<BigDecimal>.div(other: BigDecimal): Signal<BigDecimal> = map { it / other }

operator fun Signal<BigDecimal>.rem(other: Signal<BigDecimal>): Signal<BigDecimal> =
    combine(this, other) { a, b -> a % b }

operator fun Signal<BigDecimal>.rem(other: BigDecimal): Signal<BigDecimal> = map { it % other }

operator fun Signal<BigDecimal>.unaryMinus(): Signal<BigDecimal> = map { -it }

fun Signal<BigDecimal>.abs(): Signal<BigDecimal> = map { it.abs() }

fun Signal<BigDecimal>.signum(): Signal<Int> = map { it.signum() }

fun Signal<BigDecimal>.pow(exponent: Int): Signal<BigDecimal> = map { it.pow(exponent) }

infix fun Signal<BigDecimal>.gt(other: Signal<BigDecimal>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

infix fun Signal<BigDecimal>.gt(other: BigDecimal): Signal<Boolean> = map { it > other }

infix fun Signal<BigDecimal>.gte(other: Signal<BigDecimal>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

infix fun Signal<BigDecimal>.gte(other: BigDecimal): Signal<Boolean> = map { it >= other }

infix fun Signal<BigDecimal>.lt(other: Signal<BigDecimal>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

infix fun Signal<BigDecimal>.lt(other: BigDecimal): Signal<Boolean> = map { it < other }

infix fun Signal<BigDecimal>.lte(other: Signal<BigDecimal>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

infix fun Signal<BigDecimal>.lte(other: BigDecimal): Signal<Boolean> = map { it <= other }

fun Signal<BigDecimal>.coerceIn(min: Signal<BigDecimal>, max: Signal<BigDecimal>): Signal<BigDecimal> =
    combine(this, min, max) { value, lo, hi -> value.coerceIn(lo, hi) }

fun Signal<BigDecimal>.coerceAtLeast(min: Signal<BigDecimal>): Signal<BigDecimal> =
    combine(this, min) { value, lo -> value.coerceAtLeast(lo) }

fun Signal<BigDecimal>.coerceAtMost(max: Signal<BigDecimal>): Signal<BigDecimal> =
    combine(this, max) { value, hi -> value.coerceAtMost(hi) }

fun Signal<BigDecimal>.coerceIn(min: BigDecimal, max: BigDecimal): Signal<BigDecimal> = map { it.coerceIn(min, max) }

fun Signal<BigDecimal>.coerceAtLeast(min: BigDecimal): Signal<BigDecimal> = map { it.coerceAtLeast(min) }

fun Signal<BigDecimal>.coerceAtMost(max: BigDecimal): Signal<BigDecimal> = map { it.coerceAtMost(max) }

fun MutableSignal<BigDecimal>.increment(by: BigDecimal = BigDecimal.ONE) {
    update { it + by }
}

fun MutableSignal<BigDecimal>.decrement(by: BigDecimal = BigDecimal.ONE) {
    update { it - by }
}

fun Signal<BigDecimal>.divide(
    other: Signal<BigDecimal>,
    scale: Int,
    roundingMode: RoundingMode
): Signal<BigDecimal> = combine(this, other) { a, b -> a.divide(b, scale, roundingMode) }

fun Signal<BigDecimal>.setScale(
    scale: Int,
    roundingMode: RoundingMode = RoundingMode.UNNECESSARY
): Signal<BigDecimal> = map { it.setScale(scale, roundingMode) }

fun Signal<BigDecimal>.scale(): Signal<Int> = map { it.scale() }

fun Signal<BigDecimal>.precision(): Signal<Int> = map { it.precision() }

fun Signal<BigDecimal>.stripTrailingZeros(): Signal<BigDecimal> = map { it.stripTrailingZeros() }

fun Signal<BigDecimal>.toPlainString(): Signal<String> = map { it.toPlainString() }
