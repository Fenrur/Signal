@file:JvmName("JavaDurationSignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import java.time.Duration

operator fun Signal<Duration>.plus(other: Signal<Duration>): Signal<Duration> =
    combine(this, other) { value, amount -> value.plus(amount) }

operator fun Signal<Duration>.plus(other: Duration): Signal<Duration> = map { it.plus(other) }

operator fun Signal<Duration>.minus(other: Signal<Duration>): Signal<Duration> =
    combine(this, other) { value, amount -> value.minus(amount) }

operator fun Signal<Duration>.minus(other: Duration): Signal<Duration> = map { it.minus(other) }

infix fun Signal<Duration>.gt(other: Signal<Duration>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

infix fun Signal<Duration>.lt(other: Signal<Duration>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

fun Signal<Duration>.abs(): Signal<Duration> = map { it.abs() }

fun Signal<Duration>.isZero(): Signal<Boolean> = map { it.isZero }

fun Signal<Duration>.isNegative(): Signal<Boolean> = map { it.isNegative }

fun Signal<Duration>.seconds(): Signal<Long> = map { it.seconds }

fun Signal<Duration>.nano(): Signal<Int> = map { it.nano }

fun Signal<Duration>.toDays(): Signal<Long> = map { it.toDays() }

fun Signal<Duration>.toHours(): Signal<Long> = map { it.toHours() }

fun Signal<Duration>.toMinutes(): Signal<Long> = map { it.toMinutes() }

fun Signal<Duration>.toMillis(): Signal<Long> = map { it.toMillis() }

fun Signal<Duration>.toNanos(): Signal<Long> = map { it.toNanos() }

operator fun Signal<Duration>.unaryMinus(): Signal<Duration> = map { it.negated() }

operator fun Signal<Duration>.times(factor: Signal<Long>): Signal<Duration> =
    combine(this, factor) { value, n -> value.multipliedBy(n) }

operator fun Signal<Duration>.div(divisor: Signal<Long>): Signal<Duration> =
    combine(this, divisor) { value, n -> value.dividedBy(n) }

operator fun Signal<Duration>.times(factor: Long): Signal<Duration> = map { it.multipliedBy(factor) }

operator fun Signal<Duration>.div(divisor: Long): Signal<Duration> = map { it.dividedBy(divisor) }
