@file:JvmName("ZonedDateTimeSignalExtensions")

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

operator fun Signal<ZonedDateTime>.plus(other: Signal<TemporalAmount>): Signal<ZonedDateTime> =
    combine(this, other) { value, amount -> value.plus(amount) }

operator fun Signal<ZonedDateTime>.plus(other: TemporalAmount): Signal<ZonedDateTime> = map { it.plus(other) }

operator fun Signal<ZonedDateTime>.minus(other: Signal<TemporalAmount>): Signal<ZonedDateTime> =
    combine(this, other) { value, amount -> value.minus(amount) }

operator fun Signal<ZonedDateTime>.minus(other: TemporalAmount): Signal<ZonedDateTime> = map { it.minus(other) }

fun Signal<ZonedDateTime>.zone(): Signal<ZoneId> = map { it.zone }

fun Signal<ZonedDateTime>.offset(): Signal<ZoneOffset> = map { it.offset }

fun Signal<ZonedDateTime>.toInstant(): Signal<Instant> = map { it.toInstant() }

fun Signal<ZonedDateTime>.toLocalDateTime(): Signal<LocalDateTime> = map { it.toLocalDateTime() }

fun Signal<ZonedDateTime>.toLocalDate(): Signal<LocalDate> = map { it.toLocalDate() }

fun Signal<ZonedDateTime>.toLocalTime(): Signal<LocalTime> = map { it.toLocalTime() }

fun Signal<ZonedDateTime>.format(formatter: DateTimeFormatter): Signal<String> = map { it.format(formatter) }

/** Signed elapsed time from this value to [end]. */
fun Signal<ZonedDateTime>.durationUntil(end: Signal<ZonedDateTime>): Signal<Duration> =
    combine(this, end) { start, finish -> Duration.between(start, finish) }

/** Compares instants, independently of the displayed time zones. */
infix fun Signal<ZonedDateTime>.gt(other: Signal<ZonedDateTime>): Signal<Boolean> =
    combine(this, other) { a, b -> a.isAfter(b) }

/** Compares instants, independently of the displayed time zones. */
infix fun Signal<ZonedDateTime>.lt(other: Signal<ZonedDateTime>): Signal<Boolean> =
    combine(this, other) { a, b -> a.isBefore(b) }

fun Signal<ZonedDateTime>.withZoneSameInstant(zone: ZoneId): Signal<ZonedDateTime> =
    map { it.withZoneSameInstant(zone) }

fun Signal<ZonedDateTime>.withZoneSameInstant(zone: Signal<ZoneId>): Signal<ZonedDateTime> =
    combine(this, zone) { value, id -> value.withZoneSameInstant(id) }

fun Signal<ZonedDateTime>.withZoneSameLocal(zone: ZoneId): Signal<ZonedDateTime> =
    map { it.withZoneSameLocal(zone) }

fun Signal<ZonedDateTime>.withZoneSameLocal(zone: Signal<ZoneId>): Signal<ZonedDateTime> =
    combine(this, zone) { value, id -> value.withZoneSameLocal(id) }
