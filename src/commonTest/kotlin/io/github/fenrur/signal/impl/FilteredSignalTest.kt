package io.github.fenrur.signal.impl

import io.github.fenrur.signal.AbstractSignalTest
import io.github.fenrur.signal.Signal
import kotlin.test.*

class FilteredSignalTest : AbstractSignalTest<Signal<Int>>() {

    override fun createSignal(initial: Int): Signal<Int> {
        val source = DefaultMutableSignal(initial)
        return FilteredSignal(source) { it > 0 }
    }

    // ==================== FilteredSignal-specific tests ====================

    @Test
    fun `a generic filter retains its seed until a value matches`() {
        val source = DefaultMutableSignal(0)
        val filtered = FilteredSignal(source) { it > 1 }
        val values = mutableListOf<Int>()
        filtered.subscribe { values.add(it.getOrThrow()) }
        source.value = 1
        source.value = 2
        source.value = 0
        assertEquals(listOf(0, 2), values)
    }

    @Test
    fun `filtered signal returns initial value when predicate matches`() {
        val source = DefaultMutableSignal(10)
        val filtered = FilteredSignal(source) { it > 5 }

        assertEquals(10, filtered.value)
    }

    @Test
    fun `filtered signal retains last matching value when predicate fails`() {
        val source = DefaultMutableSignal(10)
        val filtered = FilteredSignal(source) { it > 5 }

        source.value = 3

        assertEquals(10, filtered.value)
    }

    @Test
    fun `filtered signal updates when new value matches predicate`() {
        val source = DefaultMutableSignal(10)
        val filtered = FilteredSignal(source) { it > 5 }

        source.value = 20

        assertEquals(20, filtered.value)
    }

    @Test
    fun `filtered signal notifies subscribers only for matching values`() {
        val source = DefaultMutableSignal(10)
        val filtered = FilteredSignal(source) { it > 5 }
        val values = mutableListOf<Int>()

        filtered.subscribe { it.onSuccess { v -> values.add(v) } }
        values.clear()

        source.value = 20
        source.value = 3
        source.value = 15

        assertEquals(listOf(20, 15), values)
    }

    @Test
    fun `filtered signal does not notify for non-matching initial value changes`() {
        val source = DefaultMutableSignal(10)
        val filtered = FilteredSignal(source) { it > 5 }
        var callCount = 0

        filtered.subscribe { callCount++ }

        source.value = 3

        assertEquals(1, callCount)
    }

    @Test
    fun `filtered signal stops receiving after close`() {
        val source = DefaultMutableSignal(10)
        val filtered = FilteredSignal(source) { it > 5 }
        val values = mutableListOf<Int>()

        filtered.subscribe { it.onSuccess { v -> values.add(v) } }
        filtered.close()
        values.clear()

        source.value = 20

        assertTrue(values.isEmpty())
    }

    @Test
    fun `unsubscribe stops receiving notifications`() {
        val source = DefaultMutableSignal(10)
        val filtered = FilteredSignal(source) { it > 5 }
        val values = mutableListOf<Int>()

        val unsubscribe = filtered.subscribe { it.onSuccess { v -> values.add(v) } }
        values.clear()

        source.value = 20
        unsubscribe()
        source.value = 30

        assertEquals(listOf(20), values)
    }

    @Test
    fun `multiple subscribers receive notifications independently`() {
        val source = DefaultMutableSignal(10)
        val filtered = FilteredSignal(source) { it > 5 }
        val values1 = mutableListOf<Int>()
        val values2 = mutableListOf<Int>()

        filtered.subscribe { it.onSuccess { v -> values1.add(v) } }
        filtered.subscribe { it.onSuccess { v -> values2.add(v) } }
        values1.clear()
        values2.clear()

        source.value = 20

        assertEquals(listOf(20), values1)
        assertEquals(listOf(20), values2)
    }

    @Test
    fun `toString shows state without the value`() {
        val source = DefaultMutableSignal(10)
        val filtered = FilteredSignal(source) { it > 5 }

        assertFalse(filtered.toString().contains("10"))
        assertTrue(filtered.toString().contains("isClosed=false"))
        assertTrue(filtered.toString().contains("FilteredSignal"))
    }

    @Test
    fun `filtered signal with complex predicate`() {
        val source = DefaultMutableSignal("hello")
        val filtered = FilteredSignal(source) { it.length > 3 }

        assertEquals("hello", filtered.value)

        source.value = "hi"
        assertEquals("hello", filtered.value)

        source.value = "world"
        assertEquals("world", filtered.value)
    }
}
