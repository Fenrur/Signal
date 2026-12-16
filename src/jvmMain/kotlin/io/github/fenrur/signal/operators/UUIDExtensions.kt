@file:JvmName("UUIDSignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import java.util.UUID

fun Signal<UUID>.version(): Signal<Int> = map { it.version() }

fun Signal<UUID>.variant(): Signal<Int> = map { it.variant() }

fun Signal<UUID>.mostSignificantBits(): Signal<Long> = map { it.mostSignificantBits }

fun Signal<UUID>.leastSignificantBits(): Signal<Long> = map { it.leastSignificantBits }

fun Signal<UUID>.isNil(): Signal<Boolean> = map { it.mostSignificantBits == 0L && it.leastSignificantBits == 0L }

infix fun Signal<UUID>.gt(other: Signal<UUID>): Signal<Boolean> =
    combine(this, other) { a, b -> a > b }

infix fun Signal<UUID>.lt(other: Signal<UUID>): Signal<Boolean> =
    combine(this, other) { a, b -> a < b }

/** UUID timestamp in 100 ns units since 1582-10-15. Requires a version 1 UUID. */
fun Signal<UUID>.timestamp(): Signal<Long> = map { it.timestamp() }

/** Requires a version 1 UUID. */
fun Signal<UUID>.clockSequence(): Signal<Int> = map { it.clockSequence() }

/** Requires a version 1 UUID. */
fun Signal<UUID>.node(): Signal<Long> = map { it.node() }
