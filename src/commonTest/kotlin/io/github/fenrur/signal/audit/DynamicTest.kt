package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import kotlin.test.*

class DynamicTest {
    private class External(
        val backing: MutableSignal<Int>,
        var refusals: Int = 0
    ) : MutableSignal<Int> by backing {
        var attempts = 0
        var active = 0
        var onDetach: (() -> Unit)? = null
        override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
            attempts++
            if (refusals > 0) { refusals--; error("temporarily unavailable") }
            val stop = backing.subscribe(listener)
            active++
            return {
                stop()
                active--
                onDetach?.invoke()
            }
        }
    }

    private fun switch(mode: String, refuseOnce: Boolean) {
        val old = External(mutableSignalOf(0))
        val next = External(mutableSignalOf(10), if (refuseOnce) 1 else 0)
        val outer = mutableSignalOf<Signal<Int>>(old)
        val current = when (mode) {
            "flatMap" -> outer.flatMap { it }
            "switchMap" -> outer.switchMap { it }
            else -> outer.flatten()
        }
        val events = mutableListOf<Int?>()
        current.subscribe { events.add(it.getOrNull()) }
        outer.value = next
        if (refuseOnce) {
            assertEquals(listOf(0, null), events)
            assertEquals(1, old.active)
            assertEquals(0, next.active)
        } else {
            assertEquals(listOf<Int?>(0, 10), events)
        }
        val read = current.value
        next.value = 11
        val beforeOld = events.toList()
        old.value = 1
        val afterOld = events.toList()
        next.value = 12
        val state = listOf(old.active, next.active, next.attempts)
        current.close()
        assertEquals(0, old.active + next.active)
        assertEquals(10, read)
        assertEquals(11, beforeOld.last())
        assertEquals(beforeOld, afterOld)
        assertEquals(12, events.last())
        assertEquals(listOf(0, 1, if (refuseOnce) 2 else 1), state)
    }

    @Test fun flattenAfterOneRefusal() = switch("flatten", true)
    @Test fun flatMapAfterOneRefusal() = switch("flatMap", true)
    @Test fun switchMapAfterOneRefusal() = switch("switchMap", true)
    @Test fun controlNormalSwitch() = switch("flatten", false)

    @Test fun rebindDuringDetachMustNotCloseTheActiveSource() {
        val a = External(mutableSignalOf(1))
        val b = mutableSignalOf(2)
        val proxy = bindableMutableSignalOf(initialSignal = a, takeOwnership = true)
        val seen = mutableListOf<Int?>()
        proxy.subscribe { seen.add(it.getOrNull()) }
        a.onDetach = { a.onDetach = null; proxy.bindTo(a) }
        proxy.bindTo(b)
        val active = proxy.currentSignal()
        assertSame(a, active)
        assertFalse(a.isClosed)
        assertTrue(b.isClosed)
        proxy.value = 3
        assertEquals(listOf<Int?>(1, 3), seen)
        assertEquals(3, proxy.value)
        proxy.close()
        assertTrue(a.isClosed)
        assertEquals(0, a.active)
    }

    @Test fun controlReentrantThirdSource() {
        val a = External(mutableSignalOf(1))
        val b = mutableSignalOf(2)
        val c = mutableSignalOf(3)
        val proxy = bindableMutableSignalOf(initialSignal = a, takeOwnership = true)
        proxy.subscribe { }
        a.onDetach = { proxy.bindTo(c) }
        proxy.bindTo(b)
        assertTrue(a.isClosed && b.isClosed && !c.isClosed)
        proxy.value = 4
        assertEquals(4, c.value)
    }

    @Test fun equalPrimaryAndIdentityHaveTheSameBatchBehavior() {
        val a = mutableSignalOf(1)
        val b = mutableSignalOf(10)
        val first = mutableListOf<Int>()
        val second = mutableListOf<Int>()
        val primary = mutableListOf<Int>()
        a.subscribe { primary.add(it.getOrThrow()) }
        a.withLatestFrom(b) { x, y -> x + y }.subscribe { first.add(it.getOrThrow()) }
        a.map { it }.withLatestFrom(b) { x, y -> x + y }.subscribe { second.add(it.getOrThrow()) }
        batch { a.value = 2; b.value = 20; a.value = 1 }
        assertEquals(listOf(1), primary)
        assertEquals(listOf(11), first)
        assertEquals(first, second, "Identity mapping changes whether the sample is delivered")
    }

    @Test fun controlFinalPrimaryChanged() {
        val a = mutableSignalOf(1)
        val b = mutableSignalOf(10)
        val first = mutableListOf<Int>()
        val second = mutableListOf<Int>()
        a.withLatestFrom(b) { x,y -> x+y }.subscribe { first.add(it.getOrThrow()) }
        a.map { it }.withLatestFrom(b) { x,y -> x+y }.subscribe { second.add(it.getOrThrow()) }
        batch { a.value = 2; b.value = 20; a.value = 3 }
        assertEquals(listOf(11,23), first)
        assertEquals(first, second)
    }

    @Test fun closedWritableSourceCannotReplaceLiveBinding() {
        val old = mutableSignalOf(0)
        val proxy = bindableMutableSignalOf(old, takeOwnership = true)
        val events = mutableListOf<Int>()
        proxy.subscribe { events.add(it.getOrThrow()) }
        val closed = mutableSignalOf(10)
        closed.close()
        assertFailsWith<IllegalStateException> { proxy.bindTo(closed) }
        assertSame(old, proxy.currentSignal())
        assertFalse(old.isClosed)
        proxy.value = 11
        assertEquals(listOf(0, 11), events)
        proxy.close()
    }

    @Test fun unbalancedEndBatchKeepsNextBatchIntact() {
        val source = mutableSignalOf(0)
        val seen = mutableListOf<Int>()
        source.subscribe { seen.add(it.getOrThrow()) }
        assertFailsWith<IllegalStateException> { io.github.fenrur.signal.impl.SignalGraph.endBatch() }
        batch {
            source.value = 1
            assertEquals(listOf(0), seen)
            source.value = 2
        }
        assertEquals(listOf(0, 2), seen)
    }
}
