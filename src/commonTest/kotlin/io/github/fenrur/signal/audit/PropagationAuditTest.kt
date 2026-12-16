package io.github.fenrur.signal.audit

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.asSignal
import io.github.fenrur.signal.batch
import io.github.fenrur.signal.bindableSignalOf
import io.github.fenrur.signal.mutableSignalOf
import io.github.fenrur.signal.operators.combine
import io.github.fenrur.signal.operators.flatten
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.onEach
import io.github.fenrur.signal.operators.withLatestFrom
import io.github.fenrur.signal.impl.EffectNode
import io.github.fenrur.signal.impl.SignalGraph
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFailsWith

class PropagationAuditTest {
    @Test
    fun pureDiamondAndNestedBatch() {
        val x = mutableSignalOf(1)
        val total = combine(x.map { it * 2 }, x.map { it * 3 }) { a, b -> a + b }
        val events = mutableListOf<Int>()
        total.subscribe { events.add(it.getOrThrow()) }
        x.value = 2
        batch {
            x.value = 3
            batch { x.value = 4 }
            assertEquals(listOf(5, 10), events.toList())
        }
        assertEquals(listOf(5, 10, 20), events.toList())
    }

    @Test
    fun sourceNotifiesOncePerBatch() {
        val x = mutableSignalOf(0)
        val events = mutableListOf<Int>()
        x.subscribe { events.add(it.getOrThrow()) }
        batch {
            x.value = 1
            batch { x.update { it + 1 } }
            x.value = 3
        }
        assertEquals(listOf(0, 3), events.toList())
    }

    @Test
    fun lateSubscriptionDoesNotConsumeAnEarlierSubscribersPendingEvent() {
        val x = mutableSignalOf(0)
        val doubled = x.map { it * 2 }
        val first = mutableListOf<Int>()
        val second = mutableListOf<Int>()
        doubled.subscribe { first.add(it.getOrThrow()) }
        batch {
            x.value = 1
            doubled.subscribe { second.add(it.getOrThrow()) }
        }
        assertEquals(listOf(0, 2) to listOf(2), first.toList() to second.toList())
    }

    @Test
    fun reentrantWriteMustNotLeaveMixedVersionsInDiamond() {
        val x = mutableSignalOf(0)
        val left = x.onEach { if (it == 1) x.value = 2 }
        val right = x.map { it }
        val pair = combine(left, right) { a, b -> a to b }
        val events = mutableListOf<Pair<Int, Int>>()
        pair.subscribe { events.add(it.getOrThrow()) }
        x.value = 1
        val current = pair.value
        assertTrue(
            current == (x.value to x.value) && events.all { it.first == it.second },
            "x=${x.value}, pair=$current, events=$events"
        )
    }

    @Test
    fun externalFlowUpdateAndIndependentTriggerCannotMixGenerations() = runTest {
        val backing = MutableStateFlow(1)
        val x = backing.asSignal(backgroundScope)
        try {
            val trigger = mutableSignalOf(0)
            val pair = combine(x, x.map { it * 10 }, trigger) { a, b, _ -> a to b }
            val events = mutableListOf<Pair<Int, Int>>()
            pair.subscribe { events.add(it.getOrThrow()) }
            testScheduler.runCurrent()
            backing.value = 2
            trigger.value = 1
            testScheduler.runCurrent()
            assertEquals(listOf(1 to 10, 2 to 20), events.toList())
        } finally {
            x.close()
        }
    }

    @Test
    fun flattenReattachesInnerAfterLastSubscriberLeaves() {
        val inner = mutableSignalOf(1)
        val outer = mutableSignalOf<Signal<Int>>(inner)
        val flat = outer.flatten()
        val unsubscribe = flat.subscribe { }
        unsubscribe()
        val events = mutableListOf<Int>()
        flat.subscribe { events.add(it.getOrThrow()) }
        inner.value = 2
        assertEquals(listOf(1, 2), events.toList())
    }

    @Test
    fun downstreamSubscriberRecoversAfterTemporaryUpstreamError() {
        val x = mutableSignalOf(0)
        val checked = x.map { if (it == 1) error("bad") else it }
        val doubled = checked.map { it * 2 }
        val events = mutableListOf<String>()
        doubled.subscribe { result ->
            events.add(result.fold({ it.toString() }, { "error" }))
        }
        x.value = 1
        x.value = 2
        x.value = 3
        assertEquals(listOf("0", "error", "4", "6"), events.toList())
    }

    @Test
    fun bindableErrorCannotInterruptUnrelatedEffects() {
        val x = mutableSignalOf(0)
        val checked = x.map { if (it == 1) error("bad") else it }
        val proxy = bindableSignalOf(initialSignal = checked)
        proxy.subscribe { }
        val unrelated = mutableSignalOf(0)
        val events = mutableListOf<Int>()
        unrelated.subscribe { events.add(it.getOrThrow()) }
        batch {
            x.value = 1
            unrelated.value = 1
        }
        assertEquals(listOf(0, 1), events.toList())
    }

    @Test
    fun onEachDeliversFailureOnceAndRecovers() {
        val x = mutableSignalOf(0)
        val calls = mutableListOf<Int>()
        val tapped = x.onEach {
            calls.add(it)
            if (it == 1) error("bad")
        }
        val events = mutableListOf<Int?>()
        tapped.subscribe { events.add(it.getOrNull()) }
        x.value = 1
        assertFailsWith<IllegalStateException> { tapped.value }
        x.value = 2
        assertEquals(listOf(0, 1, 2), calls)
        assertEquals(listOf(0, null, 2), events)
    }

    @Test
    fun samplingBothSidesOfADiamondUsesTheSameRevision() {
        val x = mutableSignalOf(0)
        val other = x.onEach { if (it == 1) x.value = 2 }
        val both = x.withLatestFrom(other)
        x.value = 1
        assertEquals(2 to 2, both.value)
    }

    @Test
    fun signalsWithEqualWrappersStillHaveDistinctInputs() {
        class Wrapper(source: Signal<Int>) : Signal<Int> by source {
            override fun equals(other: Any?) = other is Wrapper
            override fun hashCode() = 0
        }
        val a = Wrapper(mutableSignalOf(1))
        val b = Wrapper(mutableSignalOf(2))
        assertEquals(1 to 2, combine(a, b) { x, y -> x to y }.value)
    }

    @Test
    fun failingEffectDoesNotStrandAnIndependentNotification() {
        val unrelated = mutableSignalOf(0)
        val events = mutableListOf<Int>()
        unrelated.subscribe { events.add(it.getOrThrow()) }
        val broken = object : EffectNode {
            override fun markPending() = true
            override fun execute() = error("failed effect")
        }
        assertFailsWith<IllegalStateException> {
            batch {
                SignalGraph.scheduleEffect(broken)
                unrelated.value = 1
            }
        }
        assertEquals(listOf(0, 1), events.toList())
    }

    @Test
    fun removingAnotherSubscriptionPreventsPendingDelivery() {
        val x = mutableSignalOf(0)
        val events = mutableListOf<Int>()
        lateinit var cancel: () -> Unit
        x.subscribe { if (it.getOrThrow() == 1) cancel() }
        cancel = x.subscribe { events.add(it.getOrThrow()) }
        x.value = 1
        assertEquals(listOf(0), events.toList())
    }
}
