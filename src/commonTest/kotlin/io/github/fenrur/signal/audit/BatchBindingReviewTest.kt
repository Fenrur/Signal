package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.withLatestFrom
import kotlin.test.*

class BatchBindingReviewTest {
    private fun roundTrip(useBinding: Boolean, project: Boolean) {
        val original = mutableSignalOf(1)
        val primary = bindableSignalOf(initialSignal = original)
        val secondary = mutableSignalOf(10)
        val sample = primary.withLatestFrom(secondary) { a, b -> a + b }
        val view = if (project) sample.map { it } else sample
        val early = mutableListOf<Int>()
        val late = mutableListOf<Int>()
        val stopEarly = view.subscribe { early += it.getOrThrow() }
        val stopLate = batch {
            if (useBinding) primary.bindTo(signalOf(2)) else original.value = 2
            val stop = view.subscribe { late += it.getOrThrow() }
            secondary.value = 20
            if (useBinding) primary.bindTo(original) else original.value = 1
            stop
        }
        stopEarly()
        stopLate()
        assertEquals(21, view.value)
        assertEquals(listOf(11), early)
        assertEquals(listOf(12, 21), late)
    }
    @Test fun changingSourceValueIsObserved() = roundTrip(false, false)
    @Test fun changingBindingIsObserved() = roundTrip(true, false)
    @Test fun changingBindingIsObservedThroughMap() = roundTrip(true, true)
}
