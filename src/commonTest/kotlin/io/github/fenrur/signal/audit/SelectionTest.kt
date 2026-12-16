package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import kotlin.test.*

class SelectionTest {
    // Only the ID participates in equality. Neither object is mutated after creation.
    private data class Row(val id: Int) { var label = "" }

    private fun switch(id: Int, writable: Boolean) {
        val old = mutableSignalOf(Row(1).apply { label = "A" })
        val next = mutableSignalOf(Row(id).apply { label = "B" })
        val proxy: BindingView<Row>
        val replace: () -> Unit
        if (writable) {
            val p = bindableMutableSignalOf(initialSignal = old, takeOwnership = true)
            proxy = p
            replace = { p.bindTo(next) }
        } else {
            val p = bindableSignalOf(initialSignal = old, takeOwnership = true)
            proxy = p
            replace = { p.bindTo(next) }
        }
        val direct = mutableListOf<Row>()
        proxy.subscribe { direct.add(it.getOrThrow()) }
        val identity = proxy.map { it }
        val projection = identity.map { it.label }
        val events = mutableListOf<String>()
        projection.subscribe { events.add(it.getOrThrow()) }
        replace()
        val current = proxy.currentSignal()
        assertSame(next, current)
        assertTrue(old.isClosed)
        assertSame(next.value, proxy.value)
        assertSame(next.value, identity.value)
        assertEquals(if (id == 1) 1 else 2, direct.size)
        assertEquals(listOf("A", "B"), events)
        assertEquals("B" to "B", proxy.value.label to projection.value)
    }

    @Test fun equalReadOnlyBindingUsesNewObject() = switch(1, false)
    @Test fun equalWritableBindingUsesNewObject() = switch(1, true)
    @Test fun controlDifferentId() { switch(2, false); switch(2, true) }

    @Test fun flattenAfterBreakingOtherSelectorCycle() {
        val a = mutableSignalOf<Signal<Int>>(signalOf(10))
        val b = mutableSignalOf<Signal<Int>>(signalOf(20))
        val first = a.flatten()
        val second = b.flatten()
        val seen = mutableListOf<Int?>()
        first.subscribe { seen.add(it.getOrNull()) }
        b.value = first
        a.value = second
        assertEquals(listOf(10, null), seen)
        b.value = signalOf(30)
        val recovered = seen.toList()
        assertEquals(30, first.value)
        assertEquals(listOf(10, null, 30), recovered)
    }

    @Test fun controlLocalCycle() {
        val a = mutableSignalOf<Signal<Int>>(signalOf(10))
        val first = a.flatten()
        val seen = mutableListOf<Int?>()
        first.subscribe { seen.add(it.getOrNull()) }
        a.value = first
        a.value = signalOf(30)
        assertEquals(listOf(10, null, 30), seen)
    }

    @Test fun sameValueRebindDoesNotPublishASecondaryChange() {
        val primary = bindableSignalOf(initialValue = 1)
        val b = mutableSignalOf(10)
        val seen = mutableListOf<Pair<Int,Int>>()
        val src = mutableListOf<Int>()
        primary.subscribe { src.add(it.getOrThrow()) }
        val result = primary.withLatestFrom(b)
        result.subscribe { seen.add(it.getOrThrow()) }
        b.value = 20
        primary.bindTo(signalOf(1))
        assertEquals(listOf(1), src)
        assertEquals(listOf(1 to 10), seen)
        assertEquals(1 to 20, result.value)
    }

    @Test fun changingThirdSelectorRestoresNotificationsWithoutReading() {
        val a = mutableSignalOf<Signal<Int>>(signalOf(10))
        val b = mutableSignalOf<Signal<Int>>(signalOf(20))
        val c = mutableSignalOf<Signal<Int>>(signalOf(30))
        val first = a.flatten()
        val second = b.flatten()
        val third = c.flatten()
        val events = mutableListOf<Int?>()
        val stop = first.subscribe { events.add(it.getOrNull()) }
        c.value = first
        b.value = third
        a.value = second
        val healthy = mutableSignalOf(40)
        c.value = healthy
        healthy.value = 41
        assertEquals(listOf(10, null, 40, 41), events)
        stop()
    }

    @Test fun samplingNeverCallsExternalHashCode() {
        val source = object : Signal<Int> by signalOf(42) {
            override fun hashCode(): Int = error("Unexpected external hash lookup")
        }
        assertEquals(42 to 42, zip(source.map { it }, source.map { it }).value)
    }
}
