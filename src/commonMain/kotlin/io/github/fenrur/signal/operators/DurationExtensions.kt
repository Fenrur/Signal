@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.time.Duration

@JvmName("plusDuration")
operator fun Signal<Duration>.plus(other: Signal<Duration>): Signal<Duration> =
    combine(this, other) { a, b -> a + b }

@JvmName("plusDurationValue")
operator fun Signal<Duration>.plus(other: Duration): Signal<Duration> = map { it + other }

@JvmName("minusDuration")
operator fun Signal<Duration>.minus(other: Signal<Duration>): Signal<Duration> =
    combine(this, other) { a, b -> a - b }

@JvmName("minusDurationValue")
operator fun Signal<Duration>.minus(other: Duration): Signal<Duration> = map { it - other }

@JvmName("unaryMinusDuration")
operator fun Signal<Duration>.unaryMinus(): Signal<Duration> = map { -it }

@JvmName("timesDuration")
operator fun Signal<Duration>.times(factor: Signal<Int>): Signal<Duration> =
    combine(this, factor) { value, n -> value * n }

@JvmName("timesDurationValue")
operator fun Signal<Duration>.times(factor: Int): Signal<Duration> = map { it * factor }

@JvmName("divDuration")
operator fun Signal<Duration>.div(divisor: Signal<Int>): Signal<Duration> =
    combine(this, divisor) { value, n -> value / n }

@JvmName("divDurationValue")
operator fun Signal<Duration>.div(divisor: Int): Signal<Duration> = map { it / divisor }

@JvmName("ratioDuration")
operator fun Signal<Duration>.div(other: Signal<Duration>): Signal<Double> =
    combine(this, other) { a, b -> a / b }

@JvmName("ratioDurationValue")
operator fun Signal<Duration>.div(other: Duration): Signal<Double> = map { it / other }

@JvmName("gtDuration")
infix fun Signal<Duration>.gt(other: Signal<Duration>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

@JvmName("ltDuration")
infix fun Signal<Duration>.lt(other: Signal<Duration>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

@JvmName("absDuration")
fun Signal<Duration>.abs(): Signal<Duration> = map { it.absoluteValue }

@JvmName("isFiniteDuration")
fun Signal<Duration>.isFinite(): Signal<Boolean> = map { it.isFinite() }

@JvmName("isInfiniteDuration")
fun Signal<Duration>.isInfinite(): Signal<Boolean> = map { it.isInfinite() }

@JvmName("isNegativeDuration")
fun Signal<Duration>.isNegative(): Signal<Boolean> = map { it.isNegative() }

@JvmName("isPositiveDuration")
fun Signal<Duration>.isPositive(): Signal<Boolean> = map { it.isPositive() }

fun Signal<Duration>.inWholeDays(): Signal<Long> = map { it.inWholeDays }

fun Signal<Duration>.inWholeHours(): Signal<Long> = map { it.inWholeHours }

fun Signal<Duration>.inWholeMinutes(): Signal<Long> = map { it.inWholeMinutes }

fun Signal<Duration>.inWholeSeconds(): Signal<Long> = map { it.inWholeSeconds }

fun Signal<Duration>.inWholeMilliseconds(): Signal<Long> = map { it.inWholeMilliseconds }

fun Signal<Duration>.inWholeMicroseconds(): Signal<Long> = map { it.inWholeMicroseconds }

fun Signal<Duration>.inWholeNanoseconds(): Signal<Long> = map { it.inWholeNanoseconds }

fun Signal<Duration>.toIsoString(): Signal<String> = map { it.toIsoString() }
