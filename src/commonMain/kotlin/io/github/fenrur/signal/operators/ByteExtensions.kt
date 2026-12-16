@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.math.sign

/** Kotlin promotes Byte arithmetic to Int. */
@JvmName("plusByte")
operator fun Signal<Byte>.plus(other: Signal<Byte>): Signal<Int> =
    combine(this, other) { a, b -> a + b }

@JvmName("plusByteValue")
operator fun Signal<Byte>.plus(other: Byte): Signal<Int> = map { it + other }

@JvmName("minusByte")
operator fun Signal<Byte>.minus(other: Signal<Byte>): Signal<Int> =
    combine(this, other) { a, b -> a - b }

@JvmName("minusByteValue")
operator fun Signal<Byte>.minus(other: Byte): Signal<Int> = map { it - other }

@JvmName("timesByte")
operator fun Signal<Byte>.times(other: Signal<Byte>): Signal<Int> =
    combine(this, other) { a, b -> a * b }

@JvmName("timesByteValue")
operator fun Signal<Byte>.times(other: Byte): Signal<Int> = map { it * other }

@JvmName("divByte")
operator fun Signal<Byte>.div(other: Signal<Byte>): Signal<Int> =
    combine(this, other) { a, b ->
        if (b.toInt() == 0) throw ArithmeticException("Division by zero")
        a / b
    }

@JvmName("divByteValue")
operator fun Signal<Byte>.div(other: Byte): Signal<Int> =
    map {
        if (other.toInt() == 0) throw ArithmeticException("Division by zero")
        it / other
    }

@JvmName("remByte")
operator fun Signal<Byte>.rem(other: Signal<Byte>): Signal<Int> =
    combine(this, other) { a, b ->
        if (b.toInt() == 0) throw ArithmeticException("Division by zero")
        a % b
    }

@JvmName("remByteValue")
operator fun Signal<Byte>.rem(other: Byte): Signal<Int> =
    map {
        if (other.toInt() == 0) throw ArithmeticException("Division by zero")
        it % other
    }

@JvmName("unaryPlusByte")
operator fun Signal<Byte>.unaryPlus(): Signal<Int> = map { +it }

@JvmName("unaryMinusByte")
operator fun Signal<Byte>.unaryMinus(): Signal<Int> = map { -it }

@JvmName("absByte")
fun Signal<Byte>.abs(): Signal<Int> = map { kotlin.math.abs(it.toInt()) }

@JvmName("signByte")
fun Signal<Byte>.sign(): Signal<Int> = map { it.toInt().sign }

@JvmName("gtByte")
infix fun Signal<Byte>.gt(other: Signal<Byte>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

@JvmName("gtByteValue")
infix fun Signal<Byte>.gt(other: Byte): Signal<Boolean> = map { it > other }

@JvmName("gteByte")
infix fun Signal<Byte>.gte(other: Signal<Byte>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

@JvmName("gteByteValue")
infix fun Signal<Byte>.gte(other: Byte): Signal<Boolean> = map { it >= other }

@JvmName("ltByte")
infix fun Signal<Byte>.lt(other: Signal<Byte>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

@JvmName("ltByteValue")
infix fun Signal<Byte>.lt(other: Byte): Signal<Boolean> = map { it < other }

@JvmName("lteByte")
infix fun Signal<Byte>.lte(other: Signal<Byte>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

@JvmName("lteByteValue")
infix fun Signal<Byte>.lte(other: Byte): Signal<Boolean> = map { it <= other }

@JvmName("coerceInByte")
fun Signal<Byte>.coerceIn(min: Signal<Byte>, max: Signal<Byte>): Signal<Byte> =
    combine(this, min, max) { v, lo, hi -> v.coerceIn(lo, hi) }

@JvmName("coerceInByteValue")
fun Signal<Byte>.coerceIn(min: Byte, max: Byte): Signal<Byte> = map { it.coerceIn(min, max) }

@JvmName("coerceAtLeastByte")
fun Signal<Byte>.coerceAtLeast(min: Signal<Byte>): Signal<Byte> =
    combine(this, min) { value, bound -> value.coerceAtLeast(bound) }

@JvmName("coerceAtLeastByteValue")
fun Signal<Byte>.coerceAtLeast(min: Byte): Signal<Byte> = map { it.coerceAtLeast(min) }

@JvmName("coerceAtMostByte")
fun Signal<Byte>.coerceAtMost(max: Signal<Byte>): Signal<Byte> =
    combine(this, max) { value, bound -> value.coerceAtMost(bound) }

@JvmName("coerceAtMostByteValue")
fun Signal<Byte>.coerceAtMost(max: Byte): Signal<Byte> = map { it.coerceAtMost(max) }

@JvmName("countOneBitsByte")
fun Signal<Byte>.countOneBits(): Signal<Int> = map { it.countOneBits() }

@JvmName("countLeadingZeroBitsByte")
fun Signal<Byte>.countLeadingZeroBits(): Signal<Int> = map { it.countLeadingZeroBits() }

@JvmName("countTrailingZeroBitsByte")
fun Signal<Byte>.countTrailingZeroBits(): Signal<Int> = map { it.countTrailingZeroBits() }

@JvmName("toUIntByte")
fun Signal<Byte>.toUInt(): Signal<UInt> = map { it.toUInt() }

@JvmName("toULongByte")
fun Signal<Byte>.toULong(): Signal<ULong> = map { it.toULong() }

@JvmName("toUByteByte")
fun Signal<Byte>.toUByte(): Signal<UByte> = map { it.toUByte() }

@JvmName("toUShortByte")
fun Signal<Byte>.toUShort(): Signal<UShort> = map { it.toUShort() }

/** Wraps to Byte after arithmetic, like Kotlin’s inc(). */
@JvmName("incrementByte")
fun MutableSignal<Byte>.increment(by: Byte = 1) {
    update { (it + by).toByte() }
}

/** Wraps to Byte after arithmetic, like Kotlin’s dec(). */
@JvmName("decrementByte")
fun MutableSignal<Byte>.decrement(by: Byte = 1) {
    update { (it - by).toByte() }
}
