@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("plusULong")
operator fun Signal<ULong>.plus(other: Signal<ULong>): Signal<ULong> =
    combine(this, other) { a, b -> a + b }

@JvmName("plusULongValue")
operator fun Signal<ULong>.plus(other: ULong): Signal<ULong> = map { it + other }

@JvmName("minusULong")
operator fun Signal<ULong>.minus(other: Signal<ULong>): Signal<ULong> =
    combine(this, other) { a, b -> a - b }

@JvmName("minusULongValue")
operator fun Signal<ULong>.minus(other: ULong): Signal<ULong> = map { it - other }

@JvmName("timesULong")
operator fun Signal<ULong>.times(other: Signal<ULong>): Signal<ULong> =
    combine(this, other) { a, b -> a * b }

@JvmName("timesULongValue")
operator fun Signal<ULong>.times(other: ULong): Signal<ULong> = map { it * other }

@JvmName("divULong")
operator fun Signal<ULong>.div(other: Signal<ULong>): Signal<ULong> =
    combine(this, other) { a, b ->
        if (b == 0uL) throw ArithmeticException("Division by zero")
        a / b
    }

@JvmName("divULongValue")
operator fun Signal<ULong>.div(other: ULong): Signal<ULong> =
    map {
        if (other == 0uL) throw ArithmeticException("Division by zero")
        it / other
    }

@JvmName("remULong")
operator fun Signal<ULong>.rem(other: Signal<ULong>): Signal<ULong> =
    combine(this, other) { a, b ->
        if (b == 0uL) throw ArithmeticException("Division by zero")
        a % b
    }

@JvmName("remULongValue")
operator fun Signal<ULong>.rem(other: ULong): Signal<ULong> =
    map {
        if (other == 0uL) throw ArithmeticException("Division by zero")
        it % other
    }

@JvmName("gtULong")
infix fun Signal<ULong>.gt(other: Signal<ULong>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

@JvmName("gtULongValue")
infix fun Signal<ULong>.gt(other: ULong): Signal<Boolean> = map { it > other }

@JvmName("gteULong")
infix fun Signal<ULong>.gte(other: Signal<ULong>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

@JvmName("gteULongValue")
infix fun Signal<ULong>.gte(other: ULong): Signal<Boolean> = map { it >= other }

@JvmName("ltULong")
infix fun Signal<ULong>.lt(other: Signal<ULong>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

@JvmName("ltULongValue")
infix fun Signal<ULong>.lt(other: ULong): Signal<Boolean> = map { it < other }

@JvmName("lteULong")
infix fun Signal<ULong>.lte(other: Signal<ULong>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

@JvmName("lteULongValue")
infix fun Signal<ULong>.lte(other: ULong): Signal<Boolean> = map { it <= other }

@JvmName("coerceInULong")
fun Signal<ULong>.coerceIn(min: Signal<ULong>, max: Signal<ULong>): Signal<ULong> =
    combine(this, min, max) { v, lo, hi -> v.coerceIn(lo, hi) }

@JvmName("coerceInULongValue")
fun Signal<ULong>.coerceIn(min: ULong, max: ULong): Signal<ULong> = map { it.coerceIn(min, max) }

@JvmName("coerceInULongRange")
fun Signal<ULong>.coerceIn(range: ULongRange): Signal<ULong> = map { it.coerceIn(range) }

@JvmName("coerceAtLeastULong")
fun Signal<ULong>.coerceAtLeast(min: Signal<ULong>): Signal<ULong> =
    combine(this, min) { value, bound -> value.coerceAtLeast(bound) }

@JvmName("coerceAtLeastULongValue")
fun Signal<ULong>.coerceAtLeast(min: ULong): Signal<ULong> = map { it.coerceAtLeast(min) }

@JvmName("coerceAtMostULong")
fun Signal<ULong>.coerceAtMost(max: Signal<ULong>): Signal<ULong> =
    combine(this, max) { value, bound -> value.coerceAtMost(bound) }

@JvmName("coerceAtMostULongValue")
fun Signal<ULong>.coerceAtMost(max: ULong): Signal<ULong> = map { it.coerceAtMost(max) }

@JvmName("andULong")
infix fun Signal<ULong>.and(other: Signal<ULong>): Signal<ULong> =
    combine(this, other) { a, b -> a and b }

@JvmName("andULongValue")
infix fun Signal<ULong>.and(other: ULong): Signal<ULong> = map { it and other }

@JvmName("orULong")
infix fun Signal<ULong>.or(other: Signal<ULong>): Signal<ULong> =
    combine(this, other) { a, b -> a or b }

@JvmName("orULongValue")
infix fun Signal<ULong>.or(other: ULong): Signal<ULong> = map { it or other }

@JvmName("xorULong")
infix fun Signal<ULong>.xor(other: Signal<ULong>): Signal<ULong> =
    combine(this, other) { a, b -> a xor b }

@JvmName("xorULongValue")
infix fun Signal<ULong>.xor(other: ULong): Signal<ULong> = map { it xor other }

@JvmName("invULong")
fun Signal<ULong>.inv(): Signal<ULong> = map { it.inv() }

@JvmName("shlULong")
infix fun Signal<ULong>.shl(other: Signal<Int>): Signal<ULong> =
    combine(this, other) { a, b -> a shl b }

@JvmName("shlULongValue")
infix fun Signal<ULong>.shl(other: Int): Signal<ULong> = map { it shl other }

@JvmName("shrULong")
infix fun Signal<ULong>.shr(other: Signal<Int>): Signal<ULong> =
    combine(this, other) { a, b -> a shr b }

@JvmName("shrULongValue")
infix fun Signal<ULong>.shr(other: Int): Signal<ULong> = map { it shr other }

@JvmName("countOneBitsULong")
fun Signal<ULong>.countOneBits(): Signal<Int> = map { it.countOneBits() }

@JvmName("countLeadingZeroBitsULong")
fun Signal<ULong>.countLeadingZeroBits(): Signal<Int> = map { it.countLeadingZeroBits() }

@JvmName("countTrailingZeroBitsULong")
fun Signal<ULong>.countTrailingZeroBits(): Signal<Int> = map { it.countTrailingZeroBits() }

@JvmName("rotateLeftULong")
fun Signal<ULong>.rotateLeft(bitCount: Int): Signal<ULong> = map { it.rotateLeft(bitCount) }

@JvmName("rotateRightULong")
fun Signal<ULong>.rotateRight(bitCount: Int): Signal<ULong> = map { it.rotateRight(bitCount) }

@JvmName("toIntULong")
fun Signal<ULong>.toInt(): Signal<Int> = map { it.toInt() }

@JvmName("toLongULong")
fun Signal<ULong>.toLong(): Signal<Long> = map { it.toLong() }

@JvmName("toFloatULong")
fun Signal<ULong>.toFloat(): Signal<Float> = map { it.toFloat() }

@JvmName("toDoubleULong")
fun Signal<ULong>.toDouble(): Signal<Double> = map { it.toDouble() }

@JvmName("toByteULong")
fun Signal<ULong>.toByte(): Signal<Byte> = map { it.toByte() }

@JvmName("toShortULong")
fun Signal<ULong>.toShort(): Signal<Short> = map { it.toShort() }

@JvmName("toUIntULong")
fun Signal<ULong>.toUInt(): Signal<UInt> = map { it.toUInt() }

@JvmName("toUByteULong")
fun Signal<ULong>.toUByte(): Signal<UByte> = map { it.toUByte() }

@JvmName("toUShortULong")
fun Signal<ULong>.toUShort(): Signal<UShort> = map { it.toUShort() }

@JvmName("incrementULong")
fun MutableSignal<ULong>.increment(by: ULong = 1uL) {
    update { it + by }
}

@JvmName("decrementULong")
fun MutableSignal<ULong>.decrement(by: ULong = 1uL) {
    update { it - by }
}
