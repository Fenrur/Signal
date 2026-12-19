package io.github.fenrur.signal.impl

/** The result and the exact revision that produced it travel together. */
internal class Snapshot<out T>(
    val version: Long,
    val result: Result<T>,
    val trigger: NotificationTrigger? = null,
    val stateful: Boolean = false
) {
    fun triggeredSince(previous: Snapshot<*>): Boolean =
        trigger == null || previous.trigger == null || trigger.advance(previous.trigger, recheck = true).changed
}

/** Preserve the result actually seen by this listener while advancing its triggers. */
internal fun <T> Snapshot<T>.observedAfter(previous: Snapshot<T>): Snapshot<T> {
    if (trigger == null || previous.trigger == null) return this
    val progress = trigger.advance(previous.trigger, recheck = false)
    if (progress.changed && progress.trigger === trigger) return this
    return Snapshot(version, if (progress.changed) result else previous.result, progress.trigger, stateful)
}

// Equality is only a duplicate filter. If application code cannot establish
// equality, propagate the revision instead of losing it or throwing from the
// shared notification queue. A failure and a value are always distinct.
internal fun Result<*>.sameResult(other: Result<*>): Boolean =
    isSuccess == other.isSuccess && try {
        this == other
    } catch (_: Throwable) {
        false
    }
