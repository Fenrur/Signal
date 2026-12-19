package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.scan
import io.github.fenrur.signal.operators.onEach
import io.github.fenrur.signal.operators.withLatestFrom
import kotlin.test.Test
import kotlin.test.assertEquals

class NestedSamplingTest {
    private fun sample(existingListener: Boolean, projected: Boolean, finalSecondary: Int): List<Int> {
        val primary = mutableSignalOf(1)
        val secondary = mutableSignalOf(10)
        val offset = mutableSignalOf(100)
        val inner = primary.withLatestFrom(secondary) { x, y -> x + y }
        val outerPrimary = if (projected) inner.map { it } else inner
        val outer = outerPrimary.withLatestFrom(offset) { x, y -> x + y }
        val earlier = mutableListOf<Int>()
        val later = mutableListOf<Int>()
        val stop = if (existingListener) outer.subscribe { earlier += it.getOrThrow() } else null
        secondary.value = 20
        val cancel = outer.subscribe { later += it.getOrThrow() }
        offset.value = 200
        secondary.value = finalSecondary
        primary.value = 2
        cancel()
        stop?.invoke()
        if (existingListener) {
            assertEquals(if (finalSecondary == 9) listOf(111) else listOf(111, 221), earlier)
        }
        return later
    }

    @Test fun isolatedLateListenerIsUpdated() {
        assertEquals(listOf(121, 211), sample(false, false, 9))
    }

    @Test fun olderSubscriptionCannotSuppressAnUpdateForTheLateListener() {
        assertEquals(listOf(121, 211), sample(true, false, 9))
    }

    @Test fun olderSubscriptionCannotSuppressAnUpdateThroughAProjection() {
        assertEquals(listOf(121, 211), sample(true, true, 9))
    }

    @Test fun isolatedLateListenerIgnoresUnchangedPrimary() {
        assertEquals(listOf(121), sample(false, false, 19))
    }

    @Test fun olderSubscriptionCannotWakeALateListenerWhosePrimaryIsUnchanged() {
        assertEquals(listOf(121), sample(true, false, 19))
    }

    @Test fun suppressedOutputStillAdvancesTheInnerPrimary() {
        val raw = mutableSignalOf(1)
        val delta = mutableSignalOf(10)
        val offset = mutableSignalOf(100)
        val inner = raw.withLatestFrom(delta, Int::plus)
        val outer = inner.withLatestFrom(offset, Int::plus)
        val seen = mutableListOf<Int>()
        val cancel = outer.subscribe { seen.add(it.getOrThrow()) }
        offset.value = 200
        delta.value = 9
        raw.value = 2 // The inner result is still 11. The outer stays silent.
        raw.value = 1 // The inner result changes to 10.
        cancel()
        assertEquals(listOf(111, 210), seen)
    }

    @Test fun threeLevelsKeepIndependentPrimaryBaselines() {
        val raw = mutableSignalOf(1)
        val delta = mutableSignalOf(10)
        val offset = mutableSignalOf(100)
        val inner = raw.withLatestFrom(delta, Int::plus)
        val middle = inner.withLatestFrom(offset, Int::plus)
        val outer = middle.withLatestFrom(signalOf(1000), Int::plus)
        val seen = mutableListOf<Int>()
        val cancel = outer.subscribe { seen.add(it.getOrThrow()) }
        delta.value = 19
        offset.value = 90
        raw.value = 2 // The middle stays at 111, with an inner primary of 21.
        delta.value = 18
        offset.value = 100
        raw.value = 3 // The inner stays at 21. Only a read can see 121.
        assertEquals(1121, outer.value)
        raw.value = 4
        cancel()
        assertEquals(listOf(1111, 1122), seen)
    }

    @Test fun secondaryOnlyRecheckDoesNotFeedAnAccumulator() {
        val primary = mutableSignalOf(1)
        val secondary = mutableSignalOf(10)
        val totals = primary.withLatestFrom(secondary, Int::plus).scan(0, Int::plus)
        val seen = mutableListOf<Int>()
        val cancel = batch {
            val stop = totals.subscribe { seen.add(it.getOrThrow()) }
            secondary.value = 20
            stop
        }
        primary.value = 2
        cancel()
        assertEquals(listOf(11, 33), seen)
    }

    @Test fun suppressedNestedSampleDoesNotAdvanceStatefulOperators() {
        val raw = mutableSignalOf(1)
        val delta = mutableSignalOf(10)
        val offset = mutableSignalOf(100)
        val inner = raw.withLatestFrom(delta, Int::plus)
        val outer = inner.withLatestFrom(offset, Int::plus)
        val effects = mutableListOf<Int>()
        val seen = mutableListOf<Int>()
        val stop = outer.onEach { effects.add(it) }.scan(0, Int::plus).subscribe { seen.add(it.getOrThrow()) }
        offset.value = 200
        delta.value = 9
        raw.value = 2
        raw.value = 1
        stop()
        assertEquals(listOf(111, 210), effects)
        assertEquals(listOf(111, 321), seen)
    }
}
