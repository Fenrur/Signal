@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/** Kotlin promotes UByte arithmetic to UInt. */
@JvmName("plusUByte")
operator fun Signal<UByte>.plus(other: Signal<UByte>): Signal<UInt> =
    combine(this, other) { a, b -> a + b }

@JvmName("plusUByteValue")
operator fun Signal<UByte>.plus(other: UByte): Signal<UInt> = map { it + other }

@JvmName("minusUByte")
operator fun Signal<UByte>.minus(other: Signal<UByte>): Signal<UInt> =
    combine(this, other) { a, b -> a - b }

@JvmName("minusUByteValue")
operator fun Signal<UByte>.minus(other: UByte): Signal<UInt> = map { it - other }

@JvmName("timesUByte")
operator fun Signal<UByte>.times(other: Signal<UByte>): Signal<UInt> =
    combine(this, other) { a, b -> a * b }

@JvmName("timesUByteValue")
operator fun Signal<UByte>.times(other: UByte): Signal<UInt> = map { it * other }

@JvmName("divUByte")
operator fun Signal<UByte>.div(other: Signal<UByte>): Signal<UInt> =
    combine(this, other) { a, b ->
        if (b.toInt() == 0) throw ArithmeticException("Division by zero")
        a / b
    }

@JvmName("divUByteValue")
operator fun Signal<UByte>.div(other: UByte): Signal<UInt> =
    map {
        if (other.toInt() == 0) throw ArithmeticException("Division by zero")
        it / other
    }

@JvmName("remUByte")
operator fun Signal<UByte>.rem(other: Signal<UByte>): Signal<UInt> =
    combine(this, other) { a, b ->
        if (b.toInt() == 0) throw ArithmeticException("Division by zero")
        a % b
    }

@JvmName("remUByteValue")
operator fun Signal<UByte>.rem(other: UByte): Signal<UInt> =
    map {
        if (other.toInt() == 0) throw ArithmeticException("Division by zero")
        it % other
    }

@JvmName("gtUByte")
infix fun Signal<UByte>.gt(other: Signal<UByte>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

@JvmName("gtUByteValue")
infix fun Signal<UByte>.gt(other: UByte): Signal<Boolean> = map { it > other }

@JvmName("gteUByte")
infix fun Signal<UByte>.gte(other: Signal<UByte>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

@JvmName("gteUByteValue")
infix fun Signal<UByte>.gte(other: UByte): Signal<Boolean> = map { it >= other }

@JvmName("ltUByte")
infix fun Signal<UByte>.lt(other: Signal<UByte>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

@JvmName("ltUByteValue")
infix fun Signal<UByte>.lt(other: UByte): Signal<Boolean> = map { it < other }

@JvmName("lteUByte")
infix fun Signal<UByte>.lte(other: Signal<UByte>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

@JvmName("lteUByteValue")
infix fun Signal<UByte>.lte(other: UByte): Signal<Boolean> = map { it <= other }

@JvmName("coerceInUByte")
fun Signal<UByte>.coerceIn(min: Signal<UByte>, max: Signal<UByte>): Signal<UByte> =
    combine(this, min, max) { v, lo, hi -> v.coerceIn(lo, hi) }

@JvmName("coerceInUByteValue")
fun Signal<UByte>.coerceIn(min: UByte, max: UByte): Signal<UByte> = map { it.coerceIn(min, max) }

@JvmName("coerceAtLeastUByte")
fun Signal<UByte>.coerceAtLeast(min: Signal<UByte>): Signal<UByte> =
    combine(this, min) { value, bound -> value.coerceAtLeast(bound) }

@JvmName("coerceAtLeastUByteValue")
fun Signal<UByte>.coerceAtLeast(min: UByte): Signal<UByte> = map { it.coerceAtLeast(min) }

@JvmName("coerceAtMostUByte")
fun Signal<UByte>.coerceAtMost(max: Signal<UByte>): Signal<UByte> =
    combine(this, max) { value, bound -> value.coerceAtMost(bound) }

@JvmName("coerceAtMostUByteValue")
fun Signal<UByte>.coerceAtMost(max: UByte): Signal<UByte> = map { it.coerceAtMost(max) }

@JvmName("andUByte")
infix fun Signal<UByte>.and(other: Signal<UByte>): Signal<UByte> =
    combine(this, other) { a, b -> a and b }

@JvmName("andUByteValue")
infix fun Signal<UByte>.and(other: UByte): Signal<UByte> = map { it and other }

@JvmName("orUByte")
infix fun Signal<UByte>.or(other: Signal<UByte>): Signal<UByte> =
    combine(this, other) { a, b -> a or b }

@JvmName("orUByteValue")
infix fun Signal<UByte>.or(other: UByte): Signal<UByte> = map { it or other }

@JvmName("xorUByte")
infix fun Signal<UByte>.xor(other: Signal<UByte>): Signal<UByte> =
    combine(this, other) { a, b -> a xor b }

@JvmName("xorUByteValue")
infix fun Signal<UByte>.xor(other: UByte): Signal<UByte> = map { it xor other }

@JvmName("invUByte")
fun Signal<UByte>.inv(): Signal<UByte> = map { it.inv() }

@JvmName("countOneBitsUByte")
fun Signal<UByte>.countOneBits(): Signal<Int> = map { it.countOneBits() }

@JvmName("countLeadingZeroBitsUByte")
fun Signal<UByte>.countLeadingZeroBits(): Signal<Int> = map { it.countLeadingZeroBits() }

@JvmName("countTrailingZeroBitsUByte")
fun Signal<UByte>.countTrailingZeroBits(): Signal<Int> = map { it.countTrailingZeroBits() }

@JvmName("toIntUByte")
fun Signal<UByte>.toInt(): Signal<Int> = map { it.toInt() }

@JvmName("toLongUByte")
fun Signal<UByte>.toLong(): Signal<Long> = map { it.toLong() }

@JvmName("toFloatUByte")
fun Signal<UByte>.toFloat(): Signal<Float> = map { it.toFloat() }

@JvmName("toDoubleUByte")
fun Signal<UByte>.toDouble(): Signal<Double> = map { it.toDouble() }

@JvmName("toByteUByte")
fun Signal<UByte>.toByte(): Signal<Byte> = map { it.toByte() }

@JvmName("toShortUByte")
fun Signal<UByte>.toShort(): Signal<Short> = map { it.toShort() }

@JvmName("toUIntUByte")
fun Signal<UByte>.toUInt(): Signal<UInt> = map { it.toUInt() }

@JvmName("toULongUByte")
fun Signal<UByte>.toULong(): Signal<ULong> = map { it.toULong() }

@JvmName("toUShortUByte")
fun Signal<UByte>.toUShort(): Signal<UShort> = map { it.toUShort() }

/** Wraps to UByte after arithmetic, like Kotlin’s inc(). */
@JvmName("incrementUByte")
fun MutableSignal<UByte>.increment(by: UByte = 1u) {
    update { (it + by).toUByte() }
}

/** Wraps to UByte after arithmetic, like Kotlin’s dec(). */
@JvmName("decrementUByte")
fun MutableSignal<UByte>.decrement(by: UByte = 1u) {
    update { (it - by).toUByte() }
}
