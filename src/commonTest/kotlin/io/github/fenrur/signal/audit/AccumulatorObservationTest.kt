package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import kotlin.test.Test
import kotlin.test.assertEquals

class AccumulatorObservationTest {
    private fun <T> observe(fromCallback: Boolean, project: (Signal<Int>) -> Signal<T>): List<T> {
        val quantity = mutableSignalOf(1)
        val output = project(quantity)
        val seen = mutableListOf<T>()
        val cancel = output.subscribe { seen += it.getOrThrow() }
        fun writeTwoValues() {
            quantity.value = 2
            quantity.value = 3
        }
        if (fromCallback) {
            val button = mutableSignalOf(false)
            val stop = button.subscribe { if (it.getOrThrow()) writeTwoValues() }
            button.value = true
            stop()
        } else {
            writeTwoValues()
        }
        cancel()
        return seen
    }

    @Test fun directWritesMatchTheReadme() {
        assertEquals(listOf(1, 3, 6), observe(false) { it.scan(0, Int::plus) })
        assertEquals(listOf(1, 3, 6), observe(false) { it.runningReduce(Int::plus) })
        assertEquals(listOf(1 to 1, 1 to 2, 2 to 3), observe(false) { it.pairwise() })
    }

    @Test fun sequentialUpdatesFromACallbackContributeToScan() {
        assertEquals(listOf(1, 3, 6), observe(true) { it.scan(0, Int::plus) })
    }

    @Test fun sequentialUpdatesFromACallbackContributeToRunningReduce() {
        assertEquals(listOf(1, 3, 6), observe(true) { it.runningReduce(Int::plus) })
    }

    @Test fun sequentialUpdatesFromACallbackContributeToPairwise() {
        assertEquals(listOf(1 to 1, 1 to 2, 2 to 3), observe(true) { it.pairwise() })
    }

    @Test fun batchedQuantityAndUnitPriceAreConsistent() {
        val quantity = mutableSignalOf(2)
        val unitPrice = mutableSignalOf(3)
        val total = quantity * unitPrice
        val seen = mutableListOf<Int>()
        val cancel = total.subscribe { seen += it.getOrThrow() }
        batch {
            quantity.increment()
            assertEquals(9, total.value)
            unitPrice.value = 5
            assertEquals(listOf(6), seen)
        }
        cancel()
        assertEquals(listOf(6, 15), seen)
    }

    @Test fun projectedAndSampledAccumulatorsRetainEachStep() {
        assertEquals(listOf(10, 30, 60), observe(true) { it.scan(0, Int::plus).map { x -> 10 * x } })
        assertEquals(listOf(1, 3, 6), observe(true) {
            it.scan(0, Int::plus).withLatestFrom(signalOf(0), Int::plus)
        })
    }

    @Test fun sampledPrimaryFeedsEachStep() {
        assertEquals(listOf(1, 3, 6), observe(true) {
            it.withLatestFrom(signalOf(0), Int::plus).scan(0, Int::plus)
        })
    }

    @Test fun delegatedSourceFeedsEachStep() {
        assertEquals(listOf(1, 3, 6), observe(true) { source ->
            val facade = object : Signal<Int> by source {}
            facade.scan(0, Int::plus)
        })
    }

    @Test fun statefulFiltersKeepTheLastAcceptedStep() {
        assertEquals(listOf(1, 2), observe(true) { it.filter { x -> x <= 2 } })
        assertEquals(listOf(1, 2), observe(true) { it.mapNotNull { x -> x.takeIf { v -> v <= 2 } } })
        assertEquals(listOf(1, 2), observe(true) { it.distinctUntilChangedBy { x -> x / 2 } })
    }

    @Test fun explicitBatchInsideAListenerStillCoalesces() {
        val quantity = mutableSignalOf(1)
        val button = mutableSignalOf(false)
        val seen = mutableListOf<Int>()
        val cancel = quantity.runningReduce(Int::plus).subscribe { seen += it.getOrThrow() }
        val close = button.subscribe {
            if (it.getOrThrow()) batch {
                quantity.value = 2
                quantity.value = 3
            }
        }
        button.value = true
        close()
        cancel()
        assertEquals(listOf(1, 4), seen)
    }
}
