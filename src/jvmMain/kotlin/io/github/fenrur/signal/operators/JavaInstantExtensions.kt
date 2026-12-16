@file:JvmName("JavaInstantSignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

operator fun Signal<Instant>.plus(other: Signal<Duration>): Signal<Instant> =
    combine(this, other) { value, amount -> value.plus(amount) }

operator fun Signal<Instant>.plus(other: Duration): Signal<Instant> = map { it.plus(other) }

operator fun Signal<Instant>.minus(other: Signal<Duration>): Signal<Instant> =
    combine(this, other) { value, amount -> value.minus(amount) }

operator fun Signal<Instant>.minus(other: Duration): Signal<Instant> = map { it.minus(other) }

infix fun Signal<Instant>.gt(other: Signal<Instant>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

infix fun Signal<Instant>.lt(other: Signal<Instant>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

fun Signal<Instant>.epochSecond(): Signal<Long> = map { it.epochSecond }

fun Signal<Instant>.nano(): Signal<Int> = map { it.nano }

fun Signal<Instant>.toEpochMilli(): Signal<Long> = map { it.toEpochMilli() }

/** Signed elapsed time from this value to [end]. */
fun Signal<Instant>.durationUntil(end: Signal<Instant>): Signal<Duration> =
    combine(this, end) { start, finish -> Duration.between(start, finish) }

fun Signal<Instant>.atZone(zone: ZoneId): Signal<ZonedDateTime> = map { it.atZone(zone) }

fun Signal<Instant>.atZone(zone: Signal<ZoneId>): Signal<ZonedDateTime> =
    combine(this, zone) { value, id -> value.atZone(id) }
