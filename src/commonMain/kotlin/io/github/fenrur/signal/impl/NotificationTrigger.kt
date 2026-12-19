package io.github.fenrur.signal.impl

import io.github.fenrur.signal.impl.AbstractComputedSignal.Input

/**
 * Two observers can sample different primaries at the same source revision.
 * Carry the triggering inputs with the snapshot. Unary projections share
 * this information and a join can also be woken by another input.
 */
internal class NotificationTrigger private constructor(
    private val inputs: List<Input>,
    private val sample: Boolean
) {
    companion object {
        fun of(node: AbstractComputedSignal<*>, inputs: List<Input>): NotificationTrigger? = when {
            node is WithLatestFromSignal<*, *, *> -> NotificationTrigger(listOf(inputs.first()), true)
            inputs.size == 1 -> inputs.first().snapshot.trigger
            inputs.none { it.snapshot.trigger != null } -> null
            else -> NotificationTrigger(inputs, false)
        }
    }

    // A catch-up check must not run a downstream scan or onEach just to
    // discover that the only change was a readable secondary.
    fun needsSample(pass: ReadPass): Boolean {
        if (!sample) return true
        val primary = inputs.first()
        val current = pass.read(primary.signal)
        return !current.result.sameResult(primary.snapshot.result) && current.triggeredSince(primary.snapshot)
    }

    class Progress(val trigger: NotificationTrigger, val changed: Boolean) {
        // Retain the previous value for a secondary-only change, but always
        // advance the revision and the nested triggers of this observer.
        fun <T> applyTo(previous: Snapshot<T>, next: Snapshot<T>): Snapshot<T> {
            if (changed && trigger === next.trigger) return next
            return Snapshot(next.version, if (changed) next.result else previous.result, trigger, next.stateful)
        }
    }

    // Advance every level, including when a parent suppresses an equal result.
    // In that case the child still needs its new baseline for the next write.
    fun advance(previous: NotificationTrigger, recheck: Boolean): Progress {
        // Normal delivery for a plain primary has already passed the shared
        // trigger. It includes the final secondary for mid-batch subscriptions.
        if (!recheck && sample && inputs.first().snapshot.trigger == null) return Progress(this, true)
        val memo = mutableMapOf<Pair<NotificationTrigger, NotificationTrigger>, Progress>()
        val walk = DeepRecursiveFunction<Pair<NotificationTrigger, NotificationTrigger>, Progress> { pair ->
            memo[pair]?.let { return@DeepRecursiveFunction it }
            val (old, next) = pair
            if (old === next) return@DeepRecursiveFunction Progress(next, false)
            if (old.sample != next.sample || old.inputs.size != next.inputs.size) {
                return@DeepRecursiveFunction Progress(next, true)
            }
            var changed = false
            var adjusted: MutableList<Input>? = null
            for (i in next.inputs.indices) {
                val before = old.inputs[i]
                val after = next.inputs[i]
                if (before.signal !== after.signal) {
                    changed = true
                    continue
                }
                val a = before.snapshot
                val b = after.snapshot
                if (a === b) continue
                if (a.trigger != null && b.trigger != null) {
                    val child = callRecursive(a.trigger to b.trigger)
                    val retained = child.applyTo(a, b)
                    if (retained !== b) {
                        if (adjusted == null) adjusted = next.inputs.toMutableList()
                        adjusted[i] = Input(after.signal, retained)
                    }
                    if (!child.changed) continue
                }
                val same = if (next.sample) a.result.sameResult(b.result) else before.matches(after)
                if (!same) changed = true
            }
            val trigger = if (adjusted == null) next else NotificationTrigger(adjusted, next.sample)
            Progress(trigger, changed).also { memo[pair] = it }
        }
        return walk(previous to this)
    }
}
