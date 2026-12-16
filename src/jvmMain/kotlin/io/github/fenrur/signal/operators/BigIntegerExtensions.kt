@file:JvmName("BigIntegerSignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import java.math.BigDecimal
import java.math.BigInteger

operator fun Signal<BigInteger>.plus(other: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, other) { a, b -> a + b }

operator fun Signal<BigInteger>.plus(other: BigInteger): Signal<BigInteger> = map { it + other }

operator fun Signal<BigInteger>.minus(other: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, other) { a, b -> a - b }

operator fun Signal<BigInteger>.minus(other: BigInteger): Signal<BigInteger> = map { it - other }

operator fun Signal<BigInteger>.times(other: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, other) { a, b -> a * b }

operator fun Signal<BigInteger>.times(other: BigInteger): Signal<BigInteger> = map { it * other }

operator fun Signal<BigInteger>.div(other: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, other) { a, b -> a / b }

operator fun Signal<BigInteger>.div(other: BigInteger): Signal<BigInteger> = map { it / other }

operator fun Signal<BigInteger>.rem(other: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, other) { a, b -> a % b }

operator fun Signal<BigInteger>.rem(other: BigInteger): Signal<BigInteger> = map { it % other }

operator fun Signal<BigInteger>.unaryMinus(): Signal<BigInteger> = map { -it }

fun Signal<BigInteger>.abs(): Signal<BigInteger> = map { it.abs() }

fun Signal<BigInteger>.signum(): Signal<Int> = map { it.signum() }

fun Signal<BigInteger>.pow(exponent: Int): Signal<BigInteger> = map { it.pow(exponent) }

infix fun Signal<BigInteger>.gt(other: Signal<BigInteger>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

infix fun Signal<BigInteger>.gt(other: BigInteger): Signal<Boolean> = map { it > other }

infix fun Signal<BigInteger>.gte(other: Signal<BigInteger>): Signal<Boolean> =
    combine(this, other) { a, b -> a >= b }

infix fun Signal<BigInteger>.gte(other: BigInteger): Signal<Boolean> = map { it >= other }

infix fun Signal<BigInteger>.lt(other: Signal<BigInteger>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

infix fun Signal<BigInteger>.lt(other: BigInteger): Signal<Boolean> = map { it < other }

infix fun Signal<BigInteger>.lte(other: Signal<BigInteger>): Signal<Boolean> =
    combine(this, other) { a, b -> a <= b }

infix fun Signal<BigInteger>.lte(other: BigInteger): Signal<Boolean> = map { it <= other }

fun Signal<BigInteger>.coerceIn(min: Signal<BigInteger>, max: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, min, max) { value, lo, hi -> value.coerceIn(lo, hi) }

fun Signal<BigInteger>.coerceAtLeast(min: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, min) { value, lo -> value.coerceAtLeast(lo) }

fun Signal<BigInteger>.coerceAtMost(max: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, max) { value, hi -> value.coerceAtMost(hi) }

fun Signal<BigInteger>.coerceIn(min: BigInteger, max: BigInteger): Signal<BigInteger> = map { it.coerceIn(min, max) }

fun Signal<BigInteger>.coerceAtLeast(min: BigInteger): Signal<BigInteger> = map { it.coerceAtLeast(min) }

fun Signal<BigInteger>.coerceAtMost(max: BigInteger): Signal<BigInteger> = map { it.coerceAtMost(max) }

fun MutableSignal<BigInteger>.increment(by: BigInteger = BigInteger.ONE) {
    update { it + by }
}

fun MutableSignal<BigInteger>.decrement(by: BigInteger = BigInteger.ONE) {
    update { it - by }
}

fun Signal<BigInteger>.gcd(other: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, other) { a, b -> a.gcd(b) }

fun Signal<BigInteger>.bitLength(): Signal<Int> = map { it.bitLength() }

fun Signal<BigInteger>.toBigDecimal(): Signal<BigDecimal> = map { it.toBigDecimal() }

infix fun Signal<BigInteger>.and(other: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, other) { value, operand -> value.and(operand) }

infix fun Signal<BigInteger>.and(other: BigInteger): Signal<BigInteger> = map { it.and(other) }

infix fun Signal<BigInteger>.or(other: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, other) { value, operand -> value.or(operand) }

infix fun Signal<BigInteger>.or(other: BigInteger): Signal<BigInteger> = map { it.or(other) }

infix fun Signal<BigInteger>.xor(other: Signal<BigInteger>): Signal<BigInteger> =
    combine(this, other) { value, operand -> value.xor(operand) }

infix fun Signal<BigInteger>.xor(other: BigInteger): Signal<BigInteger> = map { it.xor(other) }

infix fun Signal<BigInteger>.shl(other: Signal<Int>): Signal<BigInteger> =
    combine(this, other) { value, operand -> value.shiftLeft(operand) }

infix fun Signal<BigInteger>.shl(other: Int): Signal<BigInteger> = map { it.shiftLeft(other) }

infix fun Signal<BigInteger>.shr(other: Signal<Int>): Signal<BigInteger> =
    combine(this, other) { value, operand -> value.shiftRight(operand) }

infix fun Signal<BigInteger>.shr(other: Int): Signal<BigInteger> = map { it.shiftRight(other) }

fun Signal<BigInteger>.inv(): Signal<BigInteger> = map { it.not() }
