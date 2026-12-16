package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import io.github.fenrur.signal.signalOf
import kotlin.test.*

class ClosedRangeExtensionsTest {

    @Test
    fun `bounds track both the range and the argument`() {
        val range = mutableSignalOf<ClosedRange<Int>>(2..4)
        val x = mutableSignalOf(2)
        val first = range.start()
        val last = range.endInclusive()
        val empty = range.isEmpty()
        val two = range.contains(2)
        val inside = range.contains(x)
        val value = range.clamp(x)
        assertTrue(two.value)
        assertTrue(inside.value)
        x.value = 5
        assertFalse(inside.value)
        assertEquals(4, value.value)
        range.value = 7..6
        assertTrue(empty.value)
        assertFalse(two.value)
        assertFailsWith<IllegalArgumentException> { value.value }
        range.value = 3..8
        assertEquals(3, first.value)
        assertEquals(8, last.value)
        assertEquals(5, value.value)
        assertTrue(signalOf('a'..'z').contains('z').value)
        assertFalse(signalOf(1.0..2.0).contains(2.5).value)
    }
}
