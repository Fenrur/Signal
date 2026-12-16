package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class LongArrayExtensionsTest {

    @Test
    fun `indexed reads track both signals and handle empty arrays`() {
        val x = mutableSignalOf(longArrayOf(1L, 2L))
        val index = mutableSignalOf(0)
        val size = x.size()
        val indices = x.indices()
        val empty = x.isEmpty()
        val populated = x.isNotEmpty()
        val first = x.firstOrNull()
        val last = x.lastOrNull()
        val fixed = x.getOrNull(1)
        val selected = x.getOrNull(index)
        assertEquals(2, size.value)
        assertEquals(0..1, indices.value)
        assertTrue(populated.value)
        assertEquals(1L, first.value)
        assertEquals(2L, last.value)
        assertEquals(2L, fixed.value)
        assertEquals(1L, selected.value)
        index.value = 1
        assertEquals(2L, selected.value)
        index.value = -1
        assertNull(selected.value)
        x.value = longArrayOf()
        assertTrue(empty.value)
        assertFalse(populated.value)
        assertEquals(0, size.value)
        assertNull(first.value)
        assertNull(last.value)
        assertNull(fixed.value)
    }

    @Test
    fun `indexed writes leave earlier arrays intact`() {
        val original = longArrayOf(1L, 2L)
        val x = mutableSignalOf(original)
        val other = mutableSignalOf(original.copyOf())
        val same = x.contentEquals(other)
        val list = x.toList()
        val set = x.toSet()
        assertTrue(same.value)
        x[0] = 1L
        assertSame(original, x.value)
        assertFailsWith<IndexOutOfBoundsException> { x[-1] = original[0] }
        x[0] = 2L
        assertFalse(same.value)
        assertEquals(1L, original[0])
        assertEquals(listOf(2L, 2L), list.value)
        assertEquals(setOf(2L), set.value)
        other[0] = 2L
        assertTrue(same.value)
    }

    @Test
    fun `numeric reductions follow changes and handle empty arrays`() {
        val x = mutableSignalOf(longArrayOf(2L, 1L))
        val sum = x.sum()
        val average = x.average()
        val min = x.minOrNull()
        val max = x.maxOrNull()
        assertEquals(3L, sum.value)
        assertEquals(1.5, average.value)
        assertEquals(1L, min.value)
        assertEquals(2L, max.value)
        x.value = longArrayOf()
        assertEquals(0L, sum.value)
        assertTrue(average.value.isNaN())
        assertNull(min.value)
        assertNull(max.value)
    }
}
