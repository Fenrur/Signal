@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("plusUInt")
operator fun Signal<UInt>.plus(other: Signal<UInt>): Signal<UInt> =
    combine(this, other) { a, b -> a + b }

@JvmName("plusUIntValue")
operator fun Signal<UInt>.plus(other: UInt): Signal<UInt> = map { it + other }

@JvmName("minusUInt")
operator fun Signal<UInt>.minus(other: Signal<UInt>): Signal<UInt> =
    combine(this, other) { a, b -> a - b }

@JvmName("minusUIntValue")
operator fun Signal<UInt>.minus(other: UInt): Signal<UInt> = map { it - other }

@JvmName("timesUInt")
operator fun Signal<UInt>.times(other: Signal<UInt>): Signal<UInt> =
    combine(this, other) { a, b -> a * b }

@JvmName("timesUIntValue")
operator fun Signal<UInt>.times(other: UInt): Signal<UInt> = map { it * other }

@JvmName("divUInt")
operator fun Signal<UInt>.div(other: Signal<UInt>): Signal<UInt> =
    combine(this, other) { a, b ->
        if (b == 0u) throw ArithmeticException("Division by zero")
        a / b
    }

@JvmName("divUIntValue")
operator fun Signal<UInt>.div(other: UInt): Signal<UInt> =
    map {
        if (other == 0u) throw ArithmeticException("Division by zero")
        it / other
    }

@JvmName("remUInt")
operator fun Signal<UInt>.rem(other: Signal<UInt>): Signal<UInt> =
    combine(this, other) { a, b ->
        if (b == 0u) throw ArithmeticException("Division by zero")
        a % b
    }

@JvmName("remUIntValue")
operator fun Signal<UInt>.rem(other: UInt): Signal<UInt> =
    map {
        if (other == 0u) throw ArithmeticException("Division by zero")
        it % other
    }

@JvmName("gtUInt")
infix fun Signal<UInt>.gt(other: Signal<UInt>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

@JvmName("gtUIntValue")
infix fun Signal<UInt>.gt(other: UInt): Signal<Boolean> = map { it > other }

@JvmName("gteUInt")
infix fun Signal<UInt>.gte(other: Signal<UInt>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

@JvmName("gteUIntValue")
infix fun Signal<UInt>.gte(other: UInt): Signal<Boolean> = map { it >= other }

@JvmName("ltUInt")
infix fun Signal<UInt>.lt(other: Signal<UInt>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

@JvmName("ltUIntValue")
infix fun Signal<UInt>.lt(other: UInt): Signal<Boolean> = map { it < other }

@JvmName("lteUInt")
infix fun Signal<UInt>.lte(other: Signal<UInt>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

@JvmName("lteUIntValue")
infix fun Signal<UInt>.lte(other: UInt): Signal<Boolean> = map { it <= other }

@JvmName("coerceInUInt")
fun Signal<UInt>.coerceIn(min: Signal<UInt>, max: Signal<UInt>): Signal<UInt> =
    combine(this, min, max) { v, lo, hi -> v.coerceIn(lo, hi) }

@JvmName("coerceInUIntValue")
fun Signal<UInt>.coerceIn(min: UInt, max: UInt): Signal<UInt> = map { it.coerceIn(min, max) }

@JvmName("coerceInUIntRange")
fun Signal<UInt>.coerceIn(range: UIntRange): Signal<UInt> = map { it.coerceIn(range) }

@JvmName("coerceAtLeastUInt")
fun Signal<UInt>.coerceAtLeast(min: Signal<UInt>): Signal<UInt> =
    combine(this, min) { value, bound -> value.coerceAtLeast(bound) }

@JvmName("coerceAtLeastUIntValue")
fun Signal<UInt>.coerceAtLeast(min: UInt): Signal<UInt> = map { it.coerceAtLeast(min) }

@JvmName("coerceAtMostUInt")
fun Signal<UInt>.coerceAtMost(max: Signal<UInt>): Signal<UInt> =
    combine(this, max) { value, bound -> value.coerceAtMost(bound) }

@JvmName("coerceAtMostUIntValue")
fun Signal<UInt>.coerceAtMost(max: UInt): Signal<UInt> = map { it.coerceAtMost(max) }

@JvmName("andUInt")
infix fun Signal<UInt>.and(other: Signal<UInt>): Signal<UInt> =
    combine(this, other) { a, b -> a and b }

@JvmName("andUIntValue")
infix fun Signal<UInt>.and(other: UInt): Signal<UInt> = map { it and other }

@JvmName("orUInt")
infix fun Signal<UInt>.or(other: Signal<UInt>): Signal<UInt> =
    combine(this, other) { a, b -> a or b }

@JvmName("orUIntValue")
infix fun Signal<UInt>.or(other: UInt): Signal<UInt> = map { it or other }

@JvmName("xorUInt")
infix fun Signal<UInt>.xor(other: Signal<UInt>): Signal<UInt> =
    combine(this, other) { a, b -> a xor b }

@JvmName("xorUIntValue")
infix fun Signal<UInt>.xor(other: UInt): Signal<UInt> = map { it xor other }

@JvmName("invUInt")
fun Signal<UInt>.inv(): Signal<UInt> = map { it.inv() }

@JvmName("shlUInt")
infix fun Signal<UInt>.shl(other: Signal<Int>): Signal<UInt> =
    combine(this, other) { a, b -> a shl b }

@JvmName("shlUIntValue")
infix fun Signal<UInt>.shl(other: Int): Signal<UInt> = map { it shl other }

@JvmName("shrUInt")
infix fun Signal<UInt>.shr(other: Signal<Int>): Signal<UInt> =
    combine(this, other) { a, b -> a shr b }

@JvmName("shrUIntValue")
infix fun Signal<UInt>.shr(other: Int): Signal<UInt> = map { it shr other }

@JvmName("countOneBitsUInt")
fun Signal<UInt>.countOneBits(): Signal<Int> = map { it.countOneBits() }

@JvmName("countLeadingZeroBitsUInt")
fun Signal<UInt>.countLeadingZeroBits(): Signal<Int> = map { it.countLeadingZeroBits() }

@JvmName("countTrailingZeroBitsUInt")
fun Signal<UInt>.countTrailingZeroBits(): Signal<Int> = map { it.countTrailingZeroBits() }

@JvmName("rotateLeftUInt")
fun Signal<UInt>.rotateLeft(bitCount: Int): Signal<UInt> = map { it.rotateLeft(bitCount) }

@JvmName("rotateRightUInt")
fun Signal<UInt>.rotateRight(bitCount: Int): Signal<UInt> = map { it.rotateRight(bitCount) }

@JvmName("toIntUInt")
fun Signal<UInt>.toInt(): Signal<Int> = map { it.toInt() }

@JvmName("toLongUInt")
fun Signal<UInt>.toLong(): Signal<Long> = map { it.toLong() }

@JvmName("toFloatUInt")
fun Signal<UInt>.toFloat(): Signal<Float> = map { it.toFloat() }

@JvmName("toDoubleUInt")
fun Signal<UInt>.toDouble(): Signal<Double> = map { it.toDouble() }

@JvmName("toByteUInt")
fun Signal<UInt>.toByte(): Signal<Byte> = map { it.toByte() }

@JvmName("toShortUInt")
fun Signal<UInt>.toShort(): Signal<Short> = map { it.toShort() }

@JvmName("toULongUInt")
fun Signal<UInt>.toULong(): Signal<ULong> = map { it.toULong() }

@JvmName("toUByteUInt")
fun Signal<UInt>.toUByte(): Signal<UByte> = map { it.toUByte() }

@JvmName("toUShortUInt")
fun Signal<UInt>.toUShort(): Signal<UShort> = map { it.toUShort() }

@JvmName("incrementUInt")
fun MutableSignal<UInt>.increment(by: UInt = 1u) {
    update { it + by }
}

@JvmName("decrementUInt")
fun MutableSignal<UInt>.decrement(by: UInt = 1u) {
    update { it - by }
}
