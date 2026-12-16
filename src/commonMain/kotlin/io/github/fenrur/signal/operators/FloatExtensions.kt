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

@JvmName("plusFloat")
operator fun Signal<Float>.plus(other: Signal<Float>): Signal<Float> =
    combine(this, other) { a, b -> a + b }

@JvmName("minusFloat")
operator fun Signal<Float>.minus(other: Signal<Float>): Signal<Float> =
    combine(this, other) { a, b -> a - b }

@JvmName("timesFloat")
operator fun Signal<Float>.times(other: Signal<Float>): Signal<Float> =
    combine(this, other) { a, b -> a * b }

@JvmName("divFloat")
operator fun Signal<Float>.div(other: Signal<Float>): Signal<Float> =
    combine(this, other) { a, b -> a / b }

@JvmName("plusFloatValue")
operator fun Signal<Float>.plus(other: Float): Signal<Float> = map { it + other }

@JvmName("minusFloatValue")
operator fun Signal<Float>.minus(other: Float): Signal<Float> = map { it - other }

@JvmName("timesFloatValue")
operator fun Signal<Float>.times(other: Float): Signal<Float> = map { it * other }

@JvmName("divFloatValue")
operator fun Signal<Float>.div(other: Float): Signal<Float> = map { it / other }

@JvmName("remFloat")
operator fun Signal<Float>.rem(other: Signal<Float>): Signal<Float> =
    combine(this, other) { a, b -> a % b }

@JvmName("remFloatValue")
operator fun Signal<Float>.rem(other: Float): Signal<Float> = map { it % other }

@JvmName("unaryPlusFloat")
operator fun Signal<Float>.unaryPlus(): Signal<Float> = map { +it }

@JvmName("unaryMinusFloat")
operator fun Signal<Float>.unaryMinus(): Signal<Float> = map { -it }

@JvmName("absFloat")
fun Signal<Float>.abs(): Signal<Float> = map { kotlin.math.abs(it) }

@JvmName("signFloat")
fun Signal<Float>.sign(): Signal<Float> = map { it.sign }

@JvmName("gtFloat")
infix fun Signal<Float>.gt(other: Signal<Float>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

@JvmName("gtFloatValue")
infix fun Signal<Float>.gt(other: Float): Signal<Boolean> = map { it > other }

@JvmName("gteFloat")
infix fun Signal<Float>.gte(other: Signal<Float>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

@JvmName("gteFloatValue")
infix fun Signal<Float>.gte(other: Float): Signal<Boolean> = map { it >= other }

@JvmName("ltFloat")
infix fun Signal<Float>.lt(other: Signal<Float>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

@JvmName("ltFloatValue")
infix fun Signal<Float>.lt(other: Float): Signal<Boolean> = map { it < other }

@JvmName("lteFloat")
infix fun Signal<Float>.lte(other: Signal<Float>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

@JvmName("lteFloatValue")
infix fun Signal<Float>.lte(other: Float): Signal<Boolean> = map { it <= other }

@JvmName("coerceInFloat")
fun Signal<Float>.coerceIn(min: Signal<Float>, max: Signal<Float>): Signal<Float> =
    combine(this, min, max) { v, lo, hi -> v.coerceIn(lo, hi) }

@JvmName("coerceInFloatValue")
fun Signal<Float>.coerceIn(min: Float, max: Float): Signal<Float> = map { it.coerceIn(min, max) }

@JvmName("coerceInFloatRange")
fun Signal<Float>.coerceIn(range: ClosedFloatingPointRange<Float>): Signal<Float> =
    map { it.coerceIn(range) }

@JvmName("coerceAtLeastFloat")
fun Signal<Float>.coerceAtLeast(min: Signal<Float>): Signal<Float> =
    combine(this, min) { value, bound -> value.coerceAtLeast(bound) }

@JvmName("coerceAtLeastFloatValue")
fun Signal<Float>.coerceAtLeast(min: Float): Signal<Float> = map { it.coerceAtLeast(min) }

@JvmName("coerceAtMostFloat")
fun Signal<Float>.coerceAtMost(max: Signal<Float>): Signal<Float> =
    combine(this, max) { value, bound -> value.coerceAtMost(bound) }

@JvmName("coerceAtMostFloatValue")
fun Signal<Float>.coerceAtMost(max: Float): Signal<Float> = map { it.coerceAtMost(max) }

@JvmName("isNaNFloat")
fun Signal<Float>.isNaN(): Signal<Boolean> = map { it.isNaN() }

@JvmName("isInfiniteFloat")
fun Signal<Float>.isInfinite(): Signal<Boolean> = map { it.isInfinite() }

@JvmName("isFiniteFloat")
fun Signal<Float>.isFinite(): Signal<Boolean> = map { it.isFinite() }

@JvmName("roundToIntFloat")
fun Signal<Float>.roundToInt(): Signal<Int> = map { it.roundToInt() }

@JvmName("roundToLongFloat")
fun Signal<Float>.roundToLong(): Signal<Long> = map { it.roundToLong() }

@JvmName("toBitsFloat")
fun Signal<Float>.toBits(): Signal<Int> = map { it.toBits() }

@JvmName("roundFloat")
fun Signal<Float>.round(): Signal<Float> = map { kotlin.math.round(it) }

@JvmName("ceilFloat")
fun Signal<Float>.ceil(): Signal<Float> = map { kotlin.math.ceil(it) }

@JvmName("floorFloat")
fun Signal<Float>.floor(): Signal<Float> = map { kotlin.math.floor(it) }

@JvmName("truncateFloat")
fun Signal<Float>.truncate(): Signal<Float> = map { kotlin.math.truncate(it) }

@JvmName("sqrtFloat")
fun Signal<Float>.sqrt(): Signal<Float> = map { kotlin.math.sqrt(it) }

@JvmName("powFloatInt")
fun Signal<Float>.pow(exponent: Int): Signal<Float> = map { it.pow(exponent) }

@JvmName("powFloatValue")
fun Signal<Float>.pow(exponent: Float): Signal<Float> = map { it.pow(exponent) }

@JvmName("powFloat")
fun Signal<Float>.pow(exponent: Signal<Float>): Signal<Float> =
    combine(this, exponent) { value, power -> value.pow(power) }

@JvmName("toUIntFloat")
fun Signal<Float>.toUInt(): Signal<UInt> = map { it.toUInt() }

@JvmName("toULongFloat")
fun Signal<Float>.toULong(): Signal<ULong> = map { it.toULong() }

@JvmName("incrementFloat")
fun MutableSignal<Float>.increment(by: Float = 1f) {
    update { it + by }
}

@JvmName("decrementFloat")
fun MutableSignal<Float>.decrement(by: Float = 1f) {
    update { it - by }
}
