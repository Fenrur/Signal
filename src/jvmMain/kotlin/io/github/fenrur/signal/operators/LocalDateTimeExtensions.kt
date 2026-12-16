@file:JvmName("LocalDateTimeSignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAmount

operator fun Signal<LocalDateTime>.plus(other: Signal<TemporalAmount>): Signal<LocalDateTime> =
    combine(this, other) { value, amount -> value.plus(amount) }

operator fun Signal<LocalDateTime>.plus(other: TemporalAmount): Signal<LocalDateTime> = map { it.plus(other) }

operator fun Signal<LocalDateTime>.minus(other: Signal<TemporalAmount>): Signal<LocalDateTime> =
    combine(this, other) { value, amount -> value.minus(amount) }

operator fun Signal<LocalDateTime>.minus(other: TemporalAmount): Signal<LocalDateTime> = map { it.minus(other) }

infix fun Signal<LocalDateTime>.gt(other: Signal<LocalDateTime>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

infix fun Signal<LocalDateTime>.lt(other: Signal<LocalDateTime>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

fun Signal<LocalDateTime>.toLocalDate(): Signal<LocalDate> = map { it.toLocalDate() }

fun Signal<LocalDateTime>.toLocalTime(): Signal<LocalTime> = map { it.toLocalTime() }

fun Signal<LocalDateTime>.format(formatter: DateTimeFormatter): Signal<String> = map { it.format(formatter) }

/** Signed elapsed time from this value to [end]. */
fun Signal<LocalDateTime>.durationUntil(end: Signal<LocalDateTime>): Signal<Duration> =
    combine(this, end) { start, finish -> Duration.between(start, finish) }

fun Signal<LocalDateTime>.atZone(zone: ZoneId): Signal<ZonedDateTime> = map { it.atZone(zone) }

fun Signal<LocalDateTime>.atZone(zone: Signal<ZoneId>): Signal<ZonedDateTime> =
    combine(this, zone) { value, id -> value.atZone(id) }

fun Signal<LocalDateTime>.toInstant(offset: ZoneOffset): Signal<Instant> = map { it.toInstant(offset) }

fun Signal<LocalDateTime>.toInstant(offset: Signal<ZoneOffset>): Signal<Instant> =
    combine(this, offset) { value, utcOffset -> value.toInstant(utcOffset) }
