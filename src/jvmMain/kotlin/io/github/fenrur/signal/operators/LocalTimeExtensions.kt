@file:JvmName("LocalTimeSignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

operator fun Signal<LocalTime>.plus(other: Signal<Duration>): Signal<LocalTime> =
    combine(this, other) { value, amount -> value.plus(amount) }

operator fun Signal<LocalTime>.plus(other: Duration): Signal<LocalTime> = map { it.plus(other) }

operator fun Signal<LocalTime>.minus(other: Signal<Duration>): Signal<LocalTime> =
    combine(this, other) { value, amount -> value.minus(amount) }

operator fun Signal<LocalTime>.minus(other: Duration): Signal<LocalTime> = map { it.minus(other) }

infix fun Signal<LocalTime>.gt(other: Signal<LocalTime>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

infix fun Signal<LocalTime>.lt(other: Signal<LocalTime>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

fun Signal<LocalTime>.hour(): Signal<Int> = map { it.hour }

fun Signal<LocalTime>.minute(): Signal<Int> = map { it.minute }

fun Signal<LocalTime>.second(): Signal<Int> = map { it.second }

fun Signal<LocalTime>.nano(): Signal<Int> = map { it.nano }

fun Signal<LocalTime>.toSecondOfDay(): Signal<Int> = map { it.toSecondOfDay() }

fun Signal<LocalTime>.toNanoOfDay(): Signal<Long> = map { it.toNanoOfDay() }

fun Signal<LocalTime>.format(formatter: DateTimeFormatter): Signal<String> = map { it.format(formatter) }

fun Signal<LocalTime>.plusMinutes(amount: Long): Signal<LocalTime> = map { it.plusMinutes(amount) }

fun Signal<LocalTime>.plusMinutes(amount: Signal<Long>): Signal<LocalTime> =
    combine(this, amount) { value, n -> value.plusMinutes(n) }

fun Signal<LocalTime>.minusMinutes(amount: Long): Signal<LocalTime> = map { it.minusMinutes(amount) }

fun Signal<LocalTime>.minusMinutes(amount: Signal<Long>): Signal<LocalTime> =
    combine(this, amount) { value, n -> value.minusMinutes(n) }

/** Signed elapsed time from this value to [end]. */
fun Signal<LocalTime>.durationUntil(end: Signal<LocalTime>): Signal<Duration> =
    combine(this, end) { start, finish -> Duration.between(start, finish) }

fun Signal<LocalTime>.atDate(date: LocalDate): Signal<LocalDateTime> = map { it.atDate(date) }

fun Signal<LocalTime>.atDate(date: Signal<LocalDate>): Signal<LocalDateTime> =
    combine(this, date) { clock, day -> clock.atDate(day) }
