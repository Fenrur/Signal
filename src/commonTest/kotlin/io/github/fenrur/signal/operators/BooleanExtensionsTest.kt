package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.mutableSignalOf
import io.github.fenrur.signal.signalOf
import kotlin.test.*

class BooleanExtensionsTest {

    @Test
    fun `not negates boolean signal`() {
        val source = DefaultMutableSignal(true)
        val negated = source.not()

        assertFalse(negated.value)
    }

    @Test
    fun `not updates when source changes`() {
        val source = DefaultMutableSignal(true)
        val negated = source.not()

        source.value = false

        assertTrue(negated.value)
    }

    @Test
    fun `and combines two boolean signals`() {
        val a = DefaultMutableSignal(true)
        val b = DefaultMutableSignal(true)
        val result = a.and(b)

        assertTrue(result.value)

        b.value = false
        assertFalse(result.value)
    }

    @Test
    fun `or combines two boolean signals`() {
        val a = DefaultMutableSignal(false)
        val b = DefaultMutableSignal(false)
        val result = a.or(b)

        assertFalse(result.value)

        a.value = true
        assertTrue(result.value)
    }

    @Test
    fun `xor combines two boolean signals`() {
        val a = DefaultMutableSignal(true)
        val b = DefaultMutableSignal(true)
        val result = a.xor(b)

        assertFalse(result.value)

        b.value = false
        assertTrue(result.value)
    }

    @Test
    fun `allOf returns true if all signals are true`() {
        val a = DefaultMutableSignal(true)
        val b = DefaultMutableSignal(true)
        val c = DefaultMutableSignal(true)
        val result = allOf(a, b, c)

        assertTrue(result.value)

        b.value = false
        assertFalse(result.value)
    }

    @Test
    fun `anyOf returns true if any signal is true`() {
        val a = DefaultMutableSignal(false)
        val b = DefaultMutableSignal(false)
        val c = DefaultMutableSignal(false)
        val result = anyOf(a, b, c)

        assertFalse(result.value)

        b.value = true
        assertTrue(result.value)
    }

    @Test
    fun `noneOf returns true if no signal is true`() {
        val a = DefaultMutableSignal(false)
        val b = DefaultMutableSignal(false)
        val result = noneOf(a, b)

        assertTrue(result.value)

        a.value = true
        assertFalse(result.value)
    }

    @Test
    fun `toggle flips boolean`() {
        val signal = mutableSignalOf(false)

        signal.toggle()
        assertTrue(signal.value)

        signal.toggle()
        assertFalse(signal.value)
    }

    @Test
    fun `boolean syntax accepts constants and signals`() {
        val x = mutableSignalOf(false)
        val operators = listOf(!x, x and true, x or false, x xor true, x xor signalOf(false))
        val label = x.ifElse("on", "off")
        assertEquals(listOf(true, false, false, true, false), operators.map { it.value })
        assertEquals("off", label.value)
        x.toggle()
        assertEquals(listOf(false, true, true, false, true), operators.map { it.value })
        assertEquals("on", label.value)
    }

    @Test
    fun `ifElse observes only the selected branch`() {
        val enabled = mutableSignalOf<Boolean?>(null)
        val left = mutableSignalOf(1)
        val right = mutableSignalOf(2)
        val choice: Signal<Int> = enabled.orFalse().ifElse(left, right)
        val events = mutableListOf<Int>()
        val cancel = choice.subscribe { events.add(it.getOrThrow()) }
        left.value = 3
        enabled.value = true
        right.value = 4
        left.value = 5
        enabled.value = null
        cancel()
        assertEquals(listOf(2, 3, 5, 4), events)
    }

    @Test
    fun `mixed branches observe only the selected signal`() {
        val enabled = mutableSignalOf(true)
        val quantity = DefaultMutableSignal(2)
        val mixed = enabled.ifElse(quantity, 0)
        val values = mutableListOf<Int>()
        val stop = mixed.subscribe { values.add(it.getOrThrow()) }
        quantity.value = 3
        enabled.value = false
        assertFalse(quantity.hasObservers)
        quantity.value = 4
        enabled.value = true
        stop()
        assertEquals(listOf(2, 3, 0, 4), values)

        val other: Signal<Int?> = enabled.ifElse(null, quantity)
        assertNull(other.value)
        enabled.value = false
        assertEquals(4, other.value)
    }

    @Test
    fun `empty boolean reductions use their logical identities`() {
        assertTrue(allOf().value)
        assertFalse(anyOf().value)
        assertTrue(noneOf().value)
    }
}
