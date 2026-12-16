@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sign

@JvmName("plusDouble")
operator fun Signal<Double>.plus(other: Signal<Double>): Signal<Double> =
    combine(this, other) { a, b -> a + b }

@JvmName("minusDouble")
operator fun Signal<Double>.minus(other: Signal<Double>): Signal<Double> =
    combine(this, other) { a, b -> a - b }

@JvmName("timesDouble")
operator fun Signal<Double>.times(other: Signal<Double>): Signal<Double> =
    combine(this, other) { a, b -> a * b }

@JvmName("divDouble")
operator fun Signal<Double>.div(other: Signal<Double>): Signal<Double> =
    combine(this, other) { a, b -> a / b }

@JvmName("coerceInDouble")
fun Signal<Double>.coerceIn(min: Signal<Double>, max: Signal<Double>): Signal<Double> =
    combine(this, min, max) { v, lo, hi -> v.coerceIn(lo, hi) }

@JvmName("coerceAtLeastDouble")
fun Signal<Double>.coerceAtLeast(min: Signal<Double>): Signal<Double> =
    combine(this, min) { v, lo -> v.coerceAtLeast(lo) }

@JvmName("coerceAtMostDouble")
fun Signal<Double>.coerceAtMost(max: Signal<Double>): Signal<Double> =
    combine(this, max) { v, hi -> v.coerceAtMost(hi) }

@JvmName("gtDouble")
infix fun Signal<Double>.gt(other: Signal<Double>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

@JvmName("ltDouble")
infix fun Signal<Double>.lt(other: Signal<Double>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

/**
 * Increments a double signal.
 */
@JvmName("incrementDouble")
fun MutableSignal<Double>.increment(by: Double = 1.0) {
    update { it + by }
}

/**
 * Decrements a double signal.
 */
@JvmName("decrementDouble")
fun MutableSignal<Double>.decrement(by: Double = 1.0) {
    update { it - by }
}

@JvmName("plusDoubleValue")
operator fun Signal<Double>.plus(other: Double): Signal<Double> = map { it + other }

@JvmName("minusDoubleValue")
operator fun Signal<Double>.minus(other: Double): Signal<Double> = map { it - other }

@JvmName("timesDoubleValue")
operator fun Signal<Double>.times(other: Double): Signal<Double> = map { it * other }

@JvmName("divDoubleValue")
operator fun Signal<Double>.div(other: Double): Signal<Double> = map { it / other }

@JvmName("remDouble")
operator fun Signal<Double>.rem(other: Signal<Double>): Signal<Double> =
    combine(this, other) { a, b -> a % b }

@JvmName("remDoubleValue")
operator fun Signal<Double>.rem(other: Double): Signal<Double> = map { it % other }

@JvmName("unaryPlusDouble")
operator fun Signal<Double>.unaryPlus(): Signal<Double> = map { +it }

@JvmName("unaryMinusDouble")
operator fun Signal<Double>.unaryMinus(): Signal<Double> = map { -it }

@JvmName("absDouble")
fun Signal<Double>.abs(): Signal<Double> = map { kotlin.math.abs(it) }

@JvmName("signDouble")
fun Signal<Double>.sign(): Signal<Double> = map { it.sign }

@JvmName("gtDoubleValue")
infix fun Signal<Double>.gt(other: Double): Signal<Boolean> = map { it > other }

@JvmName("gteDouble")
infix fun Signal<Double>.gte(other: Signal<Double>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

@JvmName("gteDoubleValue")
infix fun Signal<Double>.gte(other: Double): Signal<Boolean> = map { it >= other }

@JvmName("ltDoubleValue")
infix fun Signal<Double>.lt(other: Double): Signal<Boolean> = map { it < other }

@JvmName("lteDouble")
infix fun Signal<Double>.lte(other: Signal<Double>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

@JvmName("lteDoubleValue")
infix fun Signal<Double>.lte(other: Double): Signal<Boolean> = map { it <= other }

@JvmName("coerceInDoubleValue")
fun Signal<Double>.coerceIn(min: Double, max: Double): Signal<Double> =
    map { it.coerceIn(min, max) }

@JvmName("coerceInDoubleRange")
fun Signal<Double>.coerceIn(range: ClosedFloatingPointRange<Double>): Signal<Double> =
    map { it.coerceIn(range) }

@JvmName("coerceAtLeastDoubleValue")
fun Signal<Double>.coerceAtLeast(min: Double): Signal<Double> = map { it.coerceAtLeast(min) }

@JvmName("coerceAtMostDoubleValue")
fun Signal<Double>.coerceAtMost(max: Double): Signal<Double> = map { it.coerceAtMost(max) }

@JvmName("isNaNDouble")
fun Signal<Double>.isNaN(): Signal<Boolean> = map { it.isNaN() }

@JvmName("isInfiniteDouble")
fun Signal<Double>.isInfinite(): Signal<Boolean> = map { it.isInfinite() }

@JvmName("isFiniteDouble")
fun Signal<Double>.isFinite(): Signal<Boolean> = map { it.isFinite() }

@JvmName("roundToIntDouble")
fun Signal<Double>.roundToInt(): Signal<Int> = map { it.roundToInt() }

@JvmName("roundToLongDouble")
fun Signal<Double>.roundToLong(): Signal<Long> = map { it.roundToLong() }

@JvmName("toBitsDouble")
fun Signal<Double>.toBits(): Signal<Long> = map { it.toBits() }

@JvmName("roundDouble")
fun Signal<Double>.round(): Signal<Double> = map { kotlin.math.round(it) }

@JvmName("ceilDouble")
fun Signal<Double>.ceil(): Signal<Double> = map { kotlin.math.ceil(it) }

@JvmName("floorDouble")
fun Signal<Double>.floor(): Signal<Double> = map { kotlin.math.floor(it) }

@JvmName("truncateDouble")
fun Signal<Double>.truncate(): Signal<Double> = map { kotlin.math.truncate(it) }

@JvmName("sqrtDouble")
fun Signal<Double>.sqrt(): Signal<Double> = map { kotlin.math.sqrt(it) }

@JvmName("powDoubleInt")
fun Signal<Double>.pow(exponent: Int): Signal<Double> = map { it.pow(exponent) }

@JvmName("powDoubleValue")
fun Signal<Double>.pow(exponent: Double): Signal<Double> = map { it.pow(exponent) }

@JvmName("powDouble")
fun Signal<Double>.pow(exponent: Signal<Double>): Signal<Double> =
    combine(this, exponent) { value, power -> value.pow(power) }

@JvmName("toUIntDouble")
fun Signal<Double>.toUInt(): Signal<UInt> = map { it.toUInt() }

@JvmName("toULongDouble")
fun Signal<Double>.toULong(): Signal<ULong> = map { it.toULong() }
