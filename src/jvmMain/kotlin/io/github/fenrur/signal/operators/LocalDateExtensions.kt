@file:JvmName("LocalDateSignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Month
import java.time.Period
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

operator fun Signal<LocalDate>.plus(other: Signal<Period>): Signal<LocalDate> =
    combine(this, other) { value, amount -> value.plus(amount) }

operator fun Signal<LocalDate>.plus(other: Period): Signal<LocalDate> = map { it.plus(other) }

operator fun Signal<LocalDate>.minus(other: Signal<Period>): Signal<LocalDate> =
    combine(this, other) { value, amount -> value.minus(amount) }

operator fun Signal<LocalDate>.minus(other: Period): Signal<LocalDate> = map { it.minus(other) }

infix fun Signal<LocalDate>.gt(other: Signal<LocalDate>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

infix fun Signal<LocalDate>.lt(other: Signal<LocalDate>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

fun Signal<LocalDate>.year(): Signal<Int> = map { it.year }

fun Signal<LocalDate>.month(): Signal<Month> = map { it.month }

fun Signal<LocalDate>.monthValue(): Signal<Int> = map { it.monthValue }

fun Signal<LocalDate>.dayOfMonth(): Signal<Int> = map { it.dayOfMonth }

fun Signal<LocalDate>.dayOfWeek(): Signal<DayOfWeek> = map { it.dayOfWeek }

fun Signal<LocalDate>.dayOfYear(): Signal<Int> = map { it.dayOfYear }

fun Signal<LocalDate>.isLeapYear(): Signal<Boolean> = map { it.isLeapYear }

fun Signal<LocalDate>.lengthOfMonth(): Signal<Int> = map { it.lengthOfMonth() }

fun Signal<LocalDate>.toEpochDay(): Signal<Long> = map { it.toEpochDay() }

fun Signal<LocalDate>.atStartOfDay(): Signal<LocalDateTime> = map { it.atStartOfDay() }

fun Signal<LocalDate>.format(formatter: DateTimeFormatter): Signal<String> = map { it.format(formatter) }

fun Signal<LocalDate>.plusDays(amount: Long): Signal<LocalDate> = map { it.plusDays(amount) }

fun Signal<LocalDate>.plusDays(amount: Signal<Long>): Signal<LocalDate> =
    combine(this, amount) { value, n -> value.plusDays(n) }

fun Signal<LocalDate>.minusDays(amount: Long): Signal<LocalDate> = map { it.minusDays(amount) }

fun Signal<LocalDate>.minusDays(amount: Signal<Long>): Signal<LocalDate> =
    combine(this, amount) { value, n -> value.minusDays(n) }

fun Signal<LocalDate>.daysUntil(end: Signal<LocalDate>): Signal<Long> =
    combine(this, end) { start, finish -> ChronoUnit.DAYS.between(start, finish) }

fun Signal<LocalDate>.atTime(time: LocalTime): Signal<LocalDateTime> = map { it.atTime(time) }

fun Signal<LocalDate>.atTime(time: Signal<LocalTime>): Signal<LocalDateTime> =
    combine(this, time) { date, clock -> date.atTime(clock) }
