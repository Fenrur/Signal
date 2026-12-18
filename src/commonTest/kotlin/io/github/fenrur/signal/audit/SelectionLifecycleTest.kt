package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.operators.combine
import io.github.fenrur.signal.operators.flatten
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.withLatestFrom
import kotlin.test.*

class SelectionLifecycleTest {
    private fun roundTrip(route: (Signal<Signal<Int>>) -> Signal<Signal<Int>>) {
        val live = DefaultMutableSignal(10)
        val temporary = DefaultMutableSignal(20)
        val selector = mutableSignalOf<Signal<Int>>(live)
        val view = route(selector).flatten()
        val seen = mutableListOf<Result<Int>>()
        val stop = view.subscribe { seen.add(it) }
        try {
            batch {
                selector.value = temporary
                assertEquals(20, view.value)
                selector.value = live
            }
            // Reading view.value here would itself repair a stale subscription.
            assertTrue(live.hasObservers)
            assertFalse(temporary.hasObservers)
            live.value = 11
            temporary.value = 21
            live.value = 12
            assertEquals(listOf(10, 11, 12), seen.map { it.getOrThrow() })
        } finally {
            stop()
        }
        assertFalse(live.hasObservers || temporary.hasObservers)
    }

    @Test fun samplerRestoresItsRouteAfterAnIntermediateRead() = roundTrip {
        it.withLatestFrom(signalOf(Unit)) { signal, _ -> signal }
    }

    @Test fun delegatedProjectionRestoresItsRouteAfterAnIntermediateRead() = roundTrip { selector ->
        val alias = object : Signal<Signal<Int>> by selector {}
        alias.map { it }
    }

    @Test
    fun restoringTheOriginalRouteIncludesChangesWhileItWasAbsent() {
        val live = mutableSignalOf(10)
        val selector = mutableSignalOf<Signal<Int>>(live)
        val view = selector.withLatestFrom(signalOf(Unit)) { signal, _ -> signal }.flatten()
        val seen = mutableListOf<Result<Int>>()
        val stop = view.subscribe { seen.add(it) }
        batch {
            selector.value = signalOf(20)
            assertEquals(20, view.value)
            live.value = 11
            selector.value = live
        }
        stop()
        assertEquals(listOf(10, 11), seen.map { it.getOrThrow() })
    }

    @Test
    fun aComputedSelectorSampledByCycleDetectionIsStillAttached() {
        val selector = mutableSignalOf<Signal<Int>>(signalOf(1))
        val computed = signalOf<Signal<Signal<Int>>>(selector).flatten()
        val nested = signalOf(computed.flatten()).flatten()
        val seen = mutableListOf<Result<Int>>()
        val stop = nested.subscribe { seen.add(it) }
        selector.value = signalOf(2)
        stop()
        assertEquals(listOf(1, 2), seen.map { it.getOrThrow() })
    }

    @Test
    fun aPreviousReverseSelectionDoesNotCreateACycle() {
        val leftSelector = mutableSignalOf<Signal<Int>>(signalOf(1))
        val left = leftSelector.flatten()
        val raw = mutableSignalOf<Signal<Int>>(left)
        var registrations = 0
        var live = 0
        val rightSelector = object : Signal<Signal<Int>> by raw {
            override fun subscribe(listener: SubscribeListener<Signal<Int>>): UnSubscriber {
                check(++registrations <= 4) { "Repeated attempts on an acyclic path" }
                val remove = raw.subscribe(listener)
                live++
                return { remove(); live-- }
            }
        }
        val right = rightSelector.flatten()
        assertEquals(1, right.value)
        val current = mutableSignalOf(2)
        raw.value = current
        val events = mutableListOf<Result<Int>>()
        val stop = left.subscribe { events.add(it) }
        leftSelector.value = right
        current.value = 3
        stop()
        assertEquals(listOf(1, 2, 3), events.map { it.getOrThrow() })
        assertEquals(1, registrations)
        assertEquals(0, live)
    }

    @Test
    fun resubscriptionNeverStartsThePreviousSource() {
        var attempts = 0
        val old = object : Signal<Int> by signalOf(1) {
            override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
                check(++attempts == 1) { "Obsolete source was requested again" }
                listener(Result.success(1))
                return {}
            }
        }
        val selector = mutableSignalOf<Signal<Int>>(old)
        val view = selector.flatten()
        val seen = mutableListOf<Result<Int>>()
        view.subscribe { seen.add(it) }.invoke()
        val current = mutableSignalOf(2)
        selector.value = current
        val stop = view.subscribe { seen.add(it) }
        current.value = 3
        stop()
        assertEquals(listOf(1, 2, 3), seen.map { it.getOrThrow() })
        assertEquals(1, attempts)
    }

    @Test
    fun removingOneOfTwoObserversDoesNotRetryARejectedConnection() {
        val failure = IllegalStateException("rejected")
        var attempts = 0
        val refused = object : Signal<Int> by signalOf(2) {
            override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
                attempts++
                throw failure
            }
        }
        val selector = mutableSignalOf<Signal<Int>>(signalOf(1))
        val view = selector.flatten()
        val first = mutableListOf<Result<Int>>()
        val second = mutableListOf<Result<Int>>()
        val stop = view.subscribe { first.add(it) }
        val finish = view.map { it }.subscribe { second.add(it) }
        selector.value = refused
        stop()
        selector.value = signalOf(3)
        finish()
        assertEquals(1, attempts)
        assertEquals(listOf(Result.success(1), Result.failure(failure)), first)
        assertEquals(first + Result.success(3), second)
    }

    @Test
    fun dependencyTraversalSharesTheSelectorSnapshotWithTheRead() {
        var reads = 0
        val fixed = signalOf(42)
        val selector = object : Signal<Signal<Int>> by signalOf(fixed) {
            override val value: Signal<Int> get() { reads++; return fixed }
        }
        val left = selector.flatten()
        val pair = combine(left, signalOf(left).flatten()) { x, y -> x to y }
        reads = 0
        assertEquals(42 to 42, pair.value)
        assertEquals(1, reads)
    }
}
