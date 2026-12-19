package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.withLatestFrom
import kotlin.test.Test
import kotlin.test.assertEquals

class ReentrantSamplingTest {
    private fun roundTrip(changeFromCallback: Boolean) {
        val primary = mutableSignalOf(1)
        val secondary = mutableSignalOf(10)
        val combined = primary.withLatestFrom(secondary) { x, y -> x + y }
        val early = mutableListOf<Int>()
        val late = mutableListOf<Int>()
        val first = combined.subscribe { early += it.getOrThrow() }
        var second: UnSubscriber = {}
        fun change() {
            primary.value = 2
            second = combined.subscribe { late += it.getOrThrow() }
            secondary.value = 20
            primary.value = 1
        }
        if (changeFromCallback) {
            val trigger = mutableSignalOf(false)
            val stop = trigger.subscribe { if (it.getOrThrow()) change() }
            trigger.value = true
            stop()
        } else {
            batch { change() }
        }
        second()
        first()
        assertEquals(21, combined.value)
        assertEquals(listOf(12, 21), late)
    }

    @Test fun documentedBatchRoundTrip() = roundTrip(false)

    @Test fun lateSubscriberCatchesUpWhenTheSameChangesComeFromACallback() = roundTrip(true)

    private fun secondaryOnly(useDelegate: Boolean) {
        val primary = mutableSignalOf(1)
        val secondary = mutableSignalOf(10)
        val inner = primary.withLatestFrom(secondary) { x, y -> x + y }
        val source = if (useDelegate) object : Signal<Int> by inner {} else inner
        val view = source.map { it }.withLatestFrom(signalOf(100)) { x, y -> x + y }
        val seen = mutableListOf<Int>()
        val stop = batch {
            val remove = view.subscribe { seen += it.getOrThrow() }
            secondary.value = 20
            remove
        }
        primary.value = 2
        stop()
        assertEquals(listOf(111, 122), seen)
    }

    @Test fun secondaryOnlyChangeDoesNotWakeDirectProjection() = secondaryOnly(false)

    @Test fun secondaryOnlyChangeDoesNotWakeDelegatedProjection() = secondaryOnly(true)
}
