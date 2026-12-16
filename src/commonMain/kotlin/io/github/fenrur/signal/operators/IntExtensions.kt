@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.math.sign

/**
 * Adds two numeric signals.
 */
@JvmName("plusInt")
operator fun Signal<Int>.plus(other: Signal<Int>): Signal<Int> =
    combine(this, other) { a, b -> a + b }

/**
 * Subtracts two numeric signals.
 */
@JvmName("minusInt")
operator fun Signal<Int>.minus(other: Signal<Int>): Signal<Int> =
    combine(this, other) { a, b -> a - b }

/**
 * Multiplies two numeric signals.
 */
@JvmName("timesInt")
operator fun Signal<Int>.times(other: Signal<Int>): Signal<Int> =
    combine(this, other) { a, b -> a * b }

/**
 * Divides two numeric signals.
 */
@JvmName("divInt")
operator fun Signal<Int>.div(other: Signal<Int>): Signal<Int> =
    combine(this, other) { a, b ->
        if (b == 0) throw ArithmeticException("Division by zero")
        a / b
    }

/**
 * Remainder of two numeric signals.
 */
@JvmName("remInt")
operator fun Signal<Int>.rem(other: Signal<Int>): Signal<Int> =
    combine(this, other) { a, b ->
        if (b == 0) throw ArithmeticException("Division by zero")
        a % b
    }

/**
 * Coerces value to be within a range.
 */
@JvmName("coerceInInt")
fun Signal<Int>.coerceIn(min: Signal<Int>, max: Signal<Int>): Signal<Int> =
    combine(this, min, max) { v, lo, hi -> v.coerceIn(lo, hi) }

/**
 * Coerces value to be at least a minimum.
 */
@JvmName("coerceAtLeastInt")
fun Signal<Int>.coerceAtLeast(min: Signal<Int>): Signal<Int> =
    combine(this, min) { v, lo -> v.coerceAtLeast(lo) }

@JvmName("coerceAtLeastInt2")
fun Signal<Int>.coerceAtLeast(min: Int): Signal<Int> = map { it.coerceAtLeast(min) }

/**
 * Coerces value to be at most a maximum.
 */
@JvmName("coerceAtMostInt")
fun Signal<Int>.coerceAtMost(max: Signal<Int>): Signal<Int> =
    combine(this, max) { v, hi -> v.coerceAtMost(hi) }

@JvmName("coerceAtMostInt2")
fun Signal<Int>.coerceAtMost(max: Int): Signal<Int> = map { it.coerceAtMost(max) }

/**
 * Returns true if this signal's value is greater than other's.
 */
@JvmName("gtInt")
infix fun Signal<Int>.gt(other: Signal<Int>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

/**
 * Returns true if this signal's value is less than other's.
 */
@JvmName("ltInt")
infix fun Signal<Int>.lt(other: Signal<Int>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

/**
 * Increments an integer signal.
 */
@JvmName("incrementInt")
fun MutableSignal<Int>.increment(by: Int = 1) {
    update { it + by }
}

/**
 * Decrements an integer signal.
 */
@JvmName("decrementInt")
fun MutableSignal<Int>.decrement(by: Int = 1) {
    update { it - by }
}

@JvmName("plusIntValue")
operator fun Signal<Int>.plus(other: Int): Signal<Int> = map { it + other }

@JvmName("minusIntValue")
operator fun Signal<Int>.minus(other: Int): Signal<Int> = map { it - other }

@JvmName("timesIntValue")
operator fun Signal<Int>.times(other: Int): Signal<Int> = map { it * other }

@JvmName("divIntValue")
operator fun Signal<Int>.div(other: Int): Signal<Int> =
    map {
        if (other == 0) throw ArithmeticException("Division by zero")
        it / other
    }

@JvmName("remIntValue")
operator fun Signal<Int>.rem(other: Int): Signal<Int> =
    map {
        if (other == 0) throw ArithmeticException("Division by zero")
        it % other
    }

@JvmName("unaryPlusInt")
operator fun Signal<Int>.unaryPlus(): Signal<Int> = map { +it }

@JvmName("unaryMinusInt")
operator fun Signal<Int>.unaryMinus(): Signal<Int> = map { -it }

@JvmName("absInt")
fun Signal<Int>.abs(): Signal<Int> = map { kotlin.math.abs(it) }

@JvmName("signInt")
fun Signal<Int>.sign(): Signal<Int> = map { it.sign }

@JvmName("gtIntValue")
infix fun Signal<Int>.gt(other: Int): Signal<Boolean> = map { it > other }

@JvmName("gteInt")
infix fun Signal<Int>.gte(other: Signal<Int>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

@JvmName("gteIntValue")
infix fun Signal<Int>.gte(other: Int): Signal<Boolean> = map { it >= other }

@JvmName("ltIntValue")
infix fun Signal<Int>.lt(other: Int): Signal<Boolean> = map { it < other }

@JvmName("lteInt")
infix fun Signal<Int>.lte(other: Signal<Int>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

@JvmName("lteIntValue")
infix fun Signal<Int>.lte(other: Int): Signal<Boolean> = map { it <= other }

@JvmName("coerceInIntValue")
fun Signal<Int>.coerceIn(min: Int, max: Int): Signal<Int> = map { it.coerceIn(min, max) }

@JvmName("coerceInIntRange")
fun Signal<Int>.coerceIn(range: IntRange): Signal<Int> = map { it.coerceIn(range) }

@JvmName("andInt")
infix fun Signal<Int>.and(other: Signal<Int>): Signal<Int> =
    combine(this, other) { a, b -> a and b }

@JvmName("andIntValue")
infix fun Signal<Int>.and(other: Int): Signal<Int> = map { it and other }

@JvmName("orInt")
infix fun Signal<Int>.or(other: Signal<Int>): Signal<Int> =
    combine(this, other) { a, b -> a or b }

@JvmName("orIntValue")
infix fun Signal<Int>.or(other: Int): Signal<Int> = map { it or other }

@JvmName("xorInt")
infix fun Signal<Int>.xor(other: Signal<Int>): Signal<Int> =
    combine(this, other) { a, b -> a xor b }

@JvmName("xorIntValue")
infix fun Signal<Int>.xor(other: Int): Signal<Int> = map { it xor other }

@JvmName("invInt")
fun Signal<Int>.inv(): Signal<Int> = map { it.inv() }

@JvmName("shlInt")
infix fun Signal<Int>.shl(other: Signal<Int>): Signal<Int> =
    combine(this, other) { a, b -> a shl b }

@JvmName("shlIntValue")
infix fun Signal<Int>.shl(other: Int): Signal<Int> = map { it shl other }

@JvmName("shrInt")
infix fun Signal<Int>.shr(other: Signal<Int>): Signal<Int> =
    combine(this, other) { a, b -> a shr b }

@JvmName("shrIntValue")
infix fun Signal<Int>.shr(other: Int): Signal<Int> = map { it shr other }

@JvmName("ushrInt")
infix fun Signal<Int>.ushr(other: Signal<Int>): Signal<Int> =
    combine(this, other) { a, b -> a ushr b }

@JvmName("ushrIntValue")
infix fun Signal<Int>.ushr(other: Int): Signal<Int> = map { it ushr other }

@JvmName("countOneBitsInt")
fun Signal<Int>.countOneBits(): Signal<Int> = map { it.countOneBits() }

@JvmName("countLeadingZeroBitsInt")
fun Signal<Int>.countLeadingZeroBits(): Signal<Int> = map { it.countLeadingZeroBits() }

@JvmName("countTrailingZeroBitsInt")
fun Signal<Int>.countTrailingZeroBits(): Signal<Int> = map { it.countTrailingZeroBits() }

@JvmName("rotateLeftInt")
fun Signal<Int>.rotateLeft(bitCount: Int): Signal<Int> = map { it.rotateLeft(bitCount) }

@JvmName("rotateRightInt")
fun Signal<Int>.rotateRight(bitCount: Int): Signal<Int> = map { it.rotateRight(bitCount) }

@JvmName("toUIntInt")
fun Signal<Int>.toUInt(): Signal<UInt> = map { it.toUInt() }

@JvmName("toULongInt")
fun Signal<Int>.toULong(): Signal<ULong> = map { it.toULong() }

@JvmName("toUByteInt")
fun Signal<Int>.toUByte(): Signal<UByte> = map { it.toUByte() }

@JvmName("toUShortInt")
fun Signal<Int>.toUShort(): Signal<UShort> = map { it.toUShort() }
