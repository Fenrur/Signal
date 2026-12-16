@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.math.sign

/** Kotlin promotes Short arithmetic to Int. */
@JvmName("plusShort")
operator fun Signal<Short>.plus(other: Signal<Short>): Signal<Int> =
    combine(this, other) { a, b -> a + b }

@JvmName("plusShortValue")
operator fun Signal<Short>.plus(other: Short): Signal<Int> = map { it + other }

@JvmName("minusShort")
operator fun Signal<Short>.minus(other: Signal<Short>): Signal<Int> =
    combine(this, other) { a, b -> a - b }

@JvmName("minusShortValue")
operator fun Signal<Short>.minus(other: Short): Signal<Int> = map { it - other }

@JvmName("timesShort")
operator fun Signal<Short>.times(other: Signal<Short>): Signal<Int> =
    combine(this, other) { a, b -> a * b }

@JvmName("timesShortValue")
operator fun Signal<Short>.times(other: Short): Signal<Int> = map { it * other }

@JvmName("divShort")
operator fun Signal<Short>.div(other: Signal<Short>): Signal<Int> =
    combine(this, other) { a, b ->
        if (b.toInt() == 0) throw ArithmeticException("Division by zero")
        a / b
    }

@JvmName("divShortValue")
operator fun Signal<Short>.div(other: Short): Signal<Int> =
    map {
        if (other.toInt() == 0) throw ArithmeticException("Division by zero")
        it / other
    }

@JvmName("remShort")
operator fun Signal<Short>.rem(other: Signal<Short>): Signal<Int> =
    combine(this, other) { a, b ->
        if (b.toInt() == 0) throw ArithmeticException("Division by zero")
        a % b
    }

@JvmName("remShortValue")
operator fun Signal<Short>.rem(other: Short): Signal<Int> =
    map {
        if (other.toInt() == 0) throw ArithmeticException("Division by zero")
        it % other
    }

@JvmName("unaryPlusShort")
operator fun Signal<Short>.unaryPlus(): Signal<Int> = map { +it }

@JvmName("unaryMinusShort")
operator fun Signal<Short>.unaryMinus(): Signal<Int> = map { -it }

@JvmName("absShort")
fun Signal<Short>.abs(): Signal<Int> = map { kotlin.math.abs(it.toInt()) }

@JvmName("signShort")
fun Signal<Short>.sign(): Signal<Int> = map { it.toInt().sign }

@JvmName("gtShort")
infix fun Signal<Short>.gt(other: Signal<Short>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

@JvmName("gtShortValue")
infix fun Signal<Short>.gt(other: Short): Signal<Boolean> = map { it > other }

@JvmName("gteShort")
infix fun Signal<Short>.gte(other: Signal<Short>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

@JvmName("gteShortValue")
infix fun Signal<Short>.gte(other: Short): Signal<Boolean> = map { it >= other }

@JvmName("ltShort")
infix fun Signal<Short>.lt(other: Signal<Short>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

@JvmName("ltShortValue")
infix fun Signal<Short>.lt(other: Short): Signal<Boolean> = map { it < other }

@JvmName("lteShort")
infix fun Signal<Short>.lte(other: Signal<Short>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

@JvmName("lteShortValue")
infix fun Signal<Short>.lte(other: Short): Signal<Boolean> = map { it <= other }

@JvmName("coerceInShort")
fun Signal<Short>.coerceIn(min: Signal<Short>, max: Signal<Short>): Signal<Short> =
    combine(this, min, max) { v, lo, hi -> v.coerceIn(lo, hi) }

@JvmName("coerceInShortValue")
fun Signal<Short>.coerceIn(min: Short, max: Short): Signal<Short> = map { it.coerceIn(min, max) }

@JvmName("coerceAtLeastShort")
fun Signal<Short>.coerceAtLeast(min: Signal<Short>): Signal<Short> =
    combine(this, min) { value, bound -> value.coerceAtLeast(bound) }

@JvmName("coerceAtLeastShortValue")
fun Signal<Short>.coerceAtLeast(min: Short): Signal<Short> = map { it.coerceAtLeast(min) }

@JvmName("coerceAtMostShort")
fun Signal<Short>.coerceAtMost(max: Signal<Short>): Signal<Short> =
    combine(this, max) { value, bound -> value.coerceAtMost(bound) }

@JvmName("coerceAtMostShortValue")
fun Signal<Short>.coerceAtMost(max: Short): Signal<Short> = map { it.coerceAtMost(max) }

@JvmName("countOneBitsShort")
fun Signal<Short>.countOneBits(): Signal<Int> = map { it.countOneBits() }

@JvmName("countLeadingZeroBitsShort")
fun Signal<Short>.countLeadingZeroBits(): Signal<Int> = map { it.countLeadingZeroBits() }

@JvmName("countTrailingZeroBitsShort")
fun Signal<Short>.countTrailingZeroBits(): Signal<Int> = map { it.countTrailingZeroBits() }

@JvmName("toUIntShort")
fun Signal<Short>.toUInt(): Signal<UInt> = map { it.toUInt() }

@JvmName("toULongShort")
fun Signal<Short>.toULong(): Signal<ULong> = map { it.toULong() }

@JvmName("toUByteShort")
fun Signal<Short>.toUByte(): Signal<UByte> = map { it.toUByte() }

@JvmName("toUShortShort")
fun Signal<Short>.toUShort(): Signal<UShort> = map { it.toUShort() }

/** Wraps to Short after arithmetic, like Kotlin’s inc(). */
@JvmName("incrementShort")
fun MutableSignal<Short>.increment(by: Short = 1) {
    update { (it + by).toShort() }
}

/** Wraps to Short after arithmetic, like Kotlin’s dec(). */
@JvmName("decrementShort")
fun MutableSignal<Short>.decrement(by: Short = 1) {
    update { (it - by).toShort() }
}
