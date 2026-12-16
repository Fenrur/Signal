@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.math.sign

@JvmName("plusLong")
operator fun Signal<Long>.plus(other: Signal<Long>): Signal<Long> =
    combine(this, other) { a, b -> a + b }

@JvmName("minusLong")
operator fun Signal<Long>.minus(other: Signal<Long>): Signal<Long> =
    combine(this, other) { a, b -> a - b }

@JvmName("timesLong")
operator fun Signal<Long>.times(other: Signal<Long>): Signal<Long> =
    combine(this, other) { a, b -> a * b }

@JvmName("divLong")
operator fun Signal<Long>.div(other: Signal<Long>): Signal<Long> =
    combine(this, other) { a, b ->
        if (b == 0L) throw ArithmeticException("Division by zero")
        a / b
    }

@JvmName("remLong")
operator fun Signal<Long>.rem(other: Signal<Long>): Signal<Long> =
    combine(this, other) { a, b ->
        if (b == 0L) throw ArithmeticException("Division by zero")
        a % b
    }

@JvmName("coerceInLong")
fun Signal<Long>.coerceIn(min: Signal<Long>, max: Signal<Long>): Signal<Long> =
    combine(this, min, max) { v, lo, hi -> v.coerceIn(lo, hi) }

@JvmName("coerceAtLeastLong")
fun Signal<Long>.coerceAtLeast(min: Signal<Long>): Signal<Long> =
    combine(this, min) { v, lo -> v.coerceAtLeast(lo) }

@JvmName("coerceAtMostLong")
fun Signal<Long>.coerceAtMost(max: Signal<Long>): Signal<Long> =
    combine(this, max) { v, hi -> v.coerceAtMost(hi) }

@JvmName("gtLong")
infix fun Signal<Long>.gt(other: Signal<Long>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

@JvmName("ltLong")
infix fun Signal<Long>.lt(other: Signal<Long>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

/**
 * Increments a long signal.
 */
@JvmName("incrementLong")
fun MutableSignal<Long>.increment(by: Long = 1L) {
    update { it + by }
}

/**
 * Decrements a long signal.
 */
@JvmName("decrementLong")
fun MutableSignal<Long>.decrement(by: Long = 1L) {
    update { it - by }
}

@JvmName("plusLongValue")
operator fun Signal<Long>.plus(other: Long): Signal<Long> = map { it + other }

@JvmName("minusLongValue")
operator fun Signal<Long>.minus(other: Long): Signal<Long> = map { it - other }

@JvmName("timesLongValue")
operator fun Signal<Long>.times(other: Long): Signal<Long> = map { it * other }

@JvmName("divLongValue")
operator fun Signal<Long>.div(other: Long): Signal<Long> =
    map {
        if (other == 0L) throw ArithmeticException("Division by zero")
        it / other
    }

@JvmName("remLongValue")
operator fun Signal<Long>.rem(other: Long): Signal<Long> =
    map {
        if (other == 0L) throw ArithmeticException("Division by zero")
        it % other
    }

@JvmName("unaryPlusLong")
operator fun Signal<Long>.unaryPlus(): Signal<Long> = map { +it }

@JvmName("unaryMinusLong")
operator fun Signal<Long>.unaryMinus(): Signal<Long> = map { -it }

@JvmName("absLong")
fun Signal<Long>.abs(): Signal<Long> = map { kotlin.math.abs(it) }

@JvmName("signLong")
fun Signal<Long>.sign(): Signal<Int> = map { it.sign }

@JvmName("gtLongValue")
infix fun Signal<Long>.gt(other: Long): Signal<Boolean> = map { it > other }

@JvmName("gteLong")
infix fun Signal<Long>.gte(other: Signal<Long>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

@JvmName("gteLongValue")
infix fun Signal<Long>.gte(other: Long): Signal<Boolean> = map { it >= other }

@JvmName("ltLongValue")
infix fun Signal<Long>.lt(other: Long): Signal<Boolean> = map { it < other }

@JvmName("lteLong")
infix fun Signal<Long>.lte(other: Signal<Long>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

@JvmName("lteLongValue")
infix fun Signal<Long>.lte(other: Long): Signal<Boolean> = map { it <= other }

@JvmName("coerceInLongValue")
fun Signal<Long>.coerceIn(min: Long, max: Long): Signal<Long> = map { it.coerceIn(min, max) }

@JvmName("coerceInLongRange")
fun Signal<Long>.coerceIn(range: LongRange): Signal<Long> = map { it.coerceIn(range) }

@JvmName("coerceAtLeastLongValue")
fun Signal<Long>.coerceAtLeast(min: Long): Signal<Long> = map { it.coerceAtLeast(min) }

@JvmName("coerceAtMostLongValue")
fun Signal<Long>.coerceAtMost(max: Long): Signal<Long> = map { it.coerceAtMost(max) }

@JvmName("andLong")
infix fun Signal<Long>.and(other: Signal<Long>): Signal<Long> =
    combine(this, other) { a, b -> a and b }

@JvmName("andLongValue")
infix fun Signal<Long>.and(other: Long): Signal<Long> = map { it and other }

@JvmName("orLong")
infix fun Signal<Long>.or(other: Signal<Long>): Signal<Long> =
    combine(this, other) { a, b -> a or b }

@JvmName("orLongValue")
infix fun Signal<Long>.or(other: Long): Signal<Long> = map { it or other }

@JvmName("xorLong")
infix fun Signal<Long>.xor(other: Signal<Long>): Signal<Long> =
    combine(this, other) { a, b -> a xor b }

@JvmName("xorLongValue")
infix fun Signal<Long>.xor(other: Long): Signal<Long> = map { it xor other }

@JvmName("invLong")
fun Signal<Long>.inv(): Signal<Long> = map { it.inv() }

@JvmName("shlLong")
infix fun Signal<Long>.shl(other: Signal<Int>): Signal<Long> =
    combine(this, other) { a, b -> a shl b }

@JvmName("shlLongValue")
infix fun Signal<Long>.shl(other: Int): Signal<Long> = map { it shl other }

@JvmName("shrLong")
infix fun Signal<Long>.shr(other: Signal<Int>): Signal<Long> =
    combine(this, other) { a, b -> a shr b }

@JvmName("shrLongValue")
infix fun Signal<Long>.shr(other: Int): Signal<Long> = map { it shr other }

@JvmName("ushrLong")
infix fun Signal<Long>.ushr(other: Signal<Int>): Signal<Long> =
    combine(this, other) { a, b -> a ushr b }

@JvmName("ushrLongValue")
infix fun Signal<Long>.ushr(other: Int): Signal<Long> = map { it ushr other }

@JvmName("countOneBitsLong")
fun Signal<Long>.countOneBits(): Signal<Int> = map { it.countOneBits() }

@JvmName("countLeadingZeroBitsLong")
fun Signal<Long>.countLeadingZeroBits(): Signal<Int> = map { it.countLeadingZeroBits() }

@JvmName("countTrailingZeroBitsLong")
fun Signal<Long>.countTrailingZeroBits(): Signal<Int> = map { it.countTrailingZeroBits() }

@JvmName("rotateLeftLong")
fun Signal<Long>.rotateLeft(bitCount: Int): Signal<Long> = map { it.rotateLeft(bitCount) }

@JvmName("rotateRightLong")
fun Signal<Long>.rotateRight(bitCount: Int): Signal<Long> = map { it.rotateRight(bitCount) }

@JvmName("toUIntLong")
fun Signal<Long>.toUInt(): Signal<UInt> = map { it.toUInt() }

@JvmName("toULongLong")
fun Signal<Long>.toULong(): Signal<ULong> = map { it.toULong() }

@JvmName("toUByteLong")
fun Signal<Long>.toUByte(): Signal<UByte> = map { it.toUByte() }

@JvmName("toUShortLong")
fun Signal<Long>.toUShort(): Signal<UShort> = map { it.toUShort() }
