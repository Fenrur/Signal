package io.github.fenrur.signal.impl

/** The result and the exact revision that produced it travel together. */
internal class Snapshot<out T>(val version: Long, val result: Result<T>)

// Equality is only a duplicate filter. If application code cannot establish
// equality, propagate the revision instead of losing it or throwing from the
// shared notification queue. A failure and a value are always distinct.
internal fun Result<*>.sameResult(other: Result<*>): Boolean =
    isSuccess == other.isSuccess && try {
        this == other
    } catch (_: Throwable) {
        false
    }
