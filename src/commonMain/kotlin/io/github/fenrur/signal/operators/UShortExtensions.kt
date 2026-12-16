@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/** Kotlin promotes UShort arithmetic to UInt. */
@JvmName("plusUShort")
operator fun Signal<UShort>.plus(other: Signal<UShort>): Signal<UInt> =
    combine(this, other) { a, b -> a + b }

@JvmName("plusUShortValue")
operator fun Signal<UShort>.plus(other: UShort): Signal<UInt> = map { it + other }

@JvmName("minusUShort")
operator fun Signal<UShort>.minus(other: Signal<UShort>): Signal<UInt> =
    combine(this, other) { a, b -> a - b }

@JvmName("minusUShortValue")
operator fun Signal<UShort>.minus(other: UShort): Signal<UInt> = map { it - other }

@JvmName("timesUShort")
operator fun Signal<UShort>.times(other: Signal<UShort>): Signal<UInt> =
    combine(this, other) { a, b -> a * b }

@JvmName("timesUShortValue")
operator fun Signal<UShort>.times(other: UShort): Signal<UInt> = map { it * other }

@JvmName("divUShort")
operator fun Signal<UShort>.div(other: Signal<UShort>): Signal<UInt> =
    combine(this, other) { a, b ->
        if (b.toInt() == 0) throw ArithmeticException("Division by zero")
        a / b
    }

@JvmName("divUShortValue")
operator fun Signal<UShort>.div(other: UShort): Signal<UInt> =
    map {
        if (other.toInt() == 0) throw ArithmeticException("Division by zero")
        it / other
    }

@JvmName("remUShort")
operator fun Signal<UShort>.rem(other: Signal<UShort>): Signal<UInt> =
    combine(this, other) { a, b ->
        if (b.toInt() == 0) throw ArithmeticException("Division by zero")
        a % b
    }

@JvmName("remUShortValue")
operator fun Signal<UShort>.rem(other: UShort): Signal<UInt> =
    map {
        if (other.toInt() == 0) throw ArithmeticException("Division by zero")
        it % other
    }

@JvmName("gtUShort")
infix fun Signal<UShort>.gt(other: Signal<UShort>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

@JvmName("gtUShortValue")
infix fun Signal<UShort>.gt(other: UShort): Signal<Boolean> = map { it > other }

@JvmName("gteUShort")
infix fun Signal<UShort>.gte(other: Signal<UShort>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

@JvmName("gteUShortValue")
infix fun Signal<UShort>.gte(other: UShort): Signal<Boolean> = map { it >= other }

@JvmName("ltUShort")
infix fun Signal<UShort>.lt(other: Signal<UShort>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

@JvmName("ltUShortValue")
infix fun Signal<UShort>.lt(other: UShort): Signal<Boolean> = map { it < other }

@JvmName("lteUShort")
infix fun Signal<UShort>.lte(other: Signal<UShort>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

@JvmName("lteUShortValue")
infix fun Signal<UShort>.lte(other: UShort): Signal<Boolean> = map { it <= other }

@JvmName("coerceInUShort")
fun Signal<UShort>.coerceIn(min: Signal<UShort>, max: Signal<UShort>): Signal<UShort> =
    combine(this, min, max) { v, lo, hi -> v.coerceIn(lo, hi) }

@JvmName("coerceInUShortValue")
fun Signal<UShort>.coerceIn(min: UShort, max: UShort): Signal<UShort> =
    map { it.coerceIn(min, max) }

@JvmName("coerceAtLeastUShort")
fun Signal<UShort>.coerceAtLeast(min: Signal<UShort>): Signal<UShort> =
    combine(this, min) { value, bound -> value.coerceAtLeast(bound) }

@JvmName("coerceAtLeastUShortValue")
fun Signal<UShort>.coerceAtLeast(min: UShort): Signal<UShort> = map { it.coerceAtLeast(min) }

@JvmName("coerceAtMostUShort")
fun Signal<UShort>.coerceAtMost(max: Signal<UShort>): Signal<UShort> =
    combine(this, max) { value, bound -> value.coerceAtMost(bound) }

@JvmName("coerceAtMostUShortValue")
fun Signal<UShort>.coerceAtMost(max: UShort): Signal<UShort> = map { it.coerceAtMost(max) }

@JvmName("andUShort")
infix fun Signal<UShort>.and(other: Signal<UShort>): Signal<UShort> =
    combine(this, other) { a, b -> a and b }

@JvmName("andUShortValue")
infix fun Signal<UShort>.and(other: UShort): Signal<UShort> = map { it and other }

@JvmName("orUShort")
infix fun Signal<UShort>.or(other: Signal<UShort>): Signal<UShort> =
    combine(this, other) { a, b -> a or b }

@JvmName("orUShortValue")
infix fun Signal<UShort>.or(other: UShort): Signal<UShort> = map { it or other }

@JvmName("xorUShort")
infix fun Signal<UShort>.xor(other: Signal<UShort>): Signal<UShort> =
    combine(this, other) { a, b -> a xor b }

@JvmName("xorUShortValue")
infix fun Signal<UShort>.xor(other: UShort): Signal<UShort> = map { it xor other }

@JvmName("invUShort")
fun Signal<UShort>.inv(): Signal<UShort> = map { it.inv() }

@JvmName("countOneBitsUShort")
fun Signal<UShort>.countOneBits(): Signal<Int> = map { it.countOneBits() }

@JvmName("countLeadingZeroBitsUShort")
fun Signal<UShort>.countLeadingZeroBits(): Signal<Int> = map { it.countLeadingZeroBits() }

@JvmName("countTrailingZeroBitsUShort")
fun Signal<UShort>.countTrailingZeroBits(): Signal<Int> = map { it.countTrailingZeroBits() }

@JvmName("toIntUShort")
fun Signal<UShort>.toInt(): Signal<Int> = map { it.toInt() }

@JvmName("toLongUShort")
fun Signal<UShort>.toLong(): Signal<Long> = map { it.toLong() }

@JvmName("toFloatUShort")
fun Signal<UShort>.toFloat(): Signal<Float> = map { it.toFloat() }

@JvmName("toDoubleUShort")
fun Signal<UShort>.toDouble(): Signal<Double> = map { it.toDouble() }

@JvmName("toByteUShort")
fun Signal<UShort>.toByte(): Signal<Byte> = map { it.toByte() }

@JvmName("toShortUShort")
fun Signal<UShort>.toShort(): Signal<Short> = map { it.toShort() }

@JvmName("toUIntUShort")
fun Signal<UShort>.toUInt(): Signal<UInt> = map { it.toUInt() }

@JvmName("toULongUShort")
fun Signal<UShort>.toULong(): Signal<ULong> = map { it.toULong() }

@JvmName("toUByteUShort")
fun Signal<UShort>.toUByte(): Signal<UByte> = map { it.toUByte() }

/** Wraps to UShort after arithmetic, like Kotlin’s inc(). */
@JvmName("incrementUShort")
fun MutableSignal<UShort>.increment(by: UShort = 1u) {
    update { (it + by).toUShort() }
}

/** Wraps to UShort after arithmetic, like Kotlin’s dec(). */
@JvmName("decrementUShort")
fun MutableSignal<UShort>.decrement(by: UShort = 1u) {
    update { (it - by).toUShort() }
}
