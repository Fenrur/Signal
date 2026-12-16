package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.impl.AbstractBindingSignal
import io.github.fenrur.signal.impl.DefaultBindableSignal
import io.github.fenrur.signal.impl.EffectNode
import io.github.fenrur.signal.impl.SignalGraph
import io.github.fenrur.signal.operators.flatten
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.withLatestFrom
import kotlin.test.*

class SamplingRecoveryTest {
    @Test
    fun aRejectedConnectionIsOneFailedRevisionAcrossObserversAndTriggers() {
        val refusal = IllegalStateException("subscription refused")
        val backing = mutableSignalOf(4)
        var attempts = 0
        val temporary = object : Signal<Int> by backing {
            override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
                if (++attempts == 1) throw refusal
                return backing.subscribe(listener)
            }
        }
        val outer = mutableSignalOf<Signal<Int>>(signalOf(4))
        val selected = outer.flatten()
        val sampled = selected.map { it }.withLatestFrom(signalOf(1)) { a, b -> a + b }
            .withLatestFrom(signalOf(2)) { a, b -> a + b }
        val direct = mutableListOf<Result<Int>>()
        val projected = mutableListOf<Result<Int>>()
        val cancel = selected.subscribe { direct.add(it) }
        val stop = sampled.map { it }.subscribe { projected.add(it) }
        try {
            outer.value = temporary
            assertEquals(1, attempts)
            assertEquals(listOf(Result.success(4), Result.failure(refusal)), direct)
            assertEquals(listOf(Result.success(7), Result.failure(refusal)), projected)
            assertEquals(7, sampled.value)
            assertEquals(2, attempts)
            backing.value = 6
            assertEquals(9, projected.last().getOrThrow())
        } finally {
            stop()
            cancel()
        }
    }

    @Test
    fun aThrowingBatchKeepsItsCauseAndReportsAnUnexpectedFlushFailure() {
        val operation = IllegalArgumentException("operation")
        val flush = IllegalStateException("flush")
        val caught = assertFails {
            batch<Unit> {
                SignalGraph.scheduleEffect(object : EffectNode {
                    override fun markPending() = true
                    override fun execute(): Unit = throw flush
                })
                throw operation
            }
        }
        assertSame(operation, caught)
        assertSame(flush, caught.suppressedExceptions.single())
        assertFalse(SignalGraph.isInBatch())
    }

    private fun roundTrip(delegated: Boolean, projected: Boolean) {
        val raw = mutableSignalOf(1)
        val primary = if (delegated) object : Signal<Int> by raw {} else raw
        val secondary = mutableSignalOf(10)
        val sampler = primary.withLatestFrom(secondary) { a, b -> a + b }
        val view = if (projected) sampler.map { it } else sampler
        val early = mutableListOf<Int>()
        val late = mutableListOf<Int>()
        val restored = mutableListOf<Int>()
        val cancelled = mutableListOf<Int>()
        val first = view.subscribe { early.add(it.getOrThrow()) }
        val stops = batch {
            raw.value = 2
            val second = view.subscribe { late.add(it.getOrThrow()) }
            val stop = view.subscribe { cancelled.add(it.getOrThrow()) }
            batch { raw.value = 1 }
            val third = view.subscribe { restored.add(it.getOrThrow()) }
            secondary.value = 20
            stop()
            assertEquals(listOf(12), late)
            listOf(first, second, third)
        }
        assertEquals(listOf(11), early)
        assertEquals(listOf(12, 21), late)
        assertEquals(listOf(11), restored)
        assertEquals(listOf(12), cancelled)
        raw.value = 3
        assertEquals(listOf(11, 23), early)
        assertEquals(listOf(12, 21, 23), late)
        stops.forEach { it() }
    }

    @Test fun directObserversReconcileTheirOwnPrimary() = roundTrip(false, false)
    @Test fun observersOnASharedProjectionReconcileTheirOwnPrimary() = roundTrip(false, true)
    @Test fun aDelegatedPrimaryCanSuppressTheEntireRoundTrip() = roundTrip(true, true)

    @Test
    fun anIntermediateSecondaryCannotWakeAnOuterSampler() {
        val raw = mutableSignalOf(1)
        val inner = raw.withLatestFrom(signalOf(10)) { a, b -> a + b }
        val keepActive = inner.subscribe {}
        val outer = signalOf(100).withLatestFrom(inner) { a, b -> a + b }
        val events = mutableListOf<Int>()
        val stop = batch {
            raw.value = 2
            val cancel = outer.subscribe { events.add(it.getOrThrow()) }
            raw.value = 1
            cancel
        }
        assertEquals(listOf(112), events)
        stop()
        keepActive()
    }

    private fun cycle(projected: Boolean, cancel: Boolean) {
        val outer = mutableSignalOf<Signal<Int>>(signalOf(10))
        val view = outer.flatten()
        val proxy = bindableSignalOf(initialSignal = view)
        val changes = (proxy as AbstractBindingSignal<*, *>).bindingChanges
        val events = mutableListOf<Result<Int>>()
        val stop = view.subscribe { events.add(it) }
        outer.value = if (projected) proxy.map { it } else proxy
        assertEquals(2, events.size)
        assertIs<IllegalStateException>(events.last().exceptionOrNull())
        assertTrue(changes.hasObservers)
        if (cancel) stop()
        val replacement = mutableSignalOf(10)
        proxy.bindTo(replacement)
        assertFalse(changes.hasObservers)
        replacement.value = 11
        if (cancel) assertEquals(2, events.size)
        else {
            assertEquals(listOf(10, null, 10, 11), events.map { it.getOrNull() })
            stop()
        }
    }

    @Test fun directRebindBreaksACycle() = cycle(false, false)
    @Test fun rebindBreaksACycleThroughAProjection() = cycle(true, false)
    @Test fun cancellationReleasesTheCycleWatch() = cycle(true, true)

    @Test
    fun rebindBetweenCycleDetectionAndRegistrationRetriesTheInitialSample() {
        val outer = mutableSignalOf<Signal<Int>>(signalOf(10))
        val view = outer.flatten()
        val live = mutableSignalOf(30)
        val proxy = object : DefaultBindableSignal<Int>(view) {
            var switchOnRead = false

            override fun currentSignal(): Signal<Int>? {
                val previous = super.currentSignal()
                if (switchOnRead) {
                    switchOnRead = false
                    bindTo(live)
                }
                return previous
            }
        }
        outer.value = proxy
        proxy.switchOnRead = true
        val events = mutableListOf<Result<Int>>()
        val stop = view.subscribe { events.add(it) }
        live.value = 31
        stop()
        assertEquals(listOf(30, 31), events.map { it.getOrThrow() })
    }
}
