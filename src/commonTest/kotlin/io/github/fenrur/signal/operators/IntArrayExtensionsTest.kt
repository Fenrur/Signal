package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class IntArrayExtensionsTest {

    @Test
    fun `indexed reads track both signals and handle empty arrays`() {
        val x = mutableSignalOf(intArrayOf(1, 2))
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
        assertEquals(1, first.value)
        assertEquals(2, last.value)
        assertEquals(2, fixed.value)
        assertEquals(1, selected.value)
        index.value = 1
        assertEquals(2, selected.value)
        index.value = -1
        assertNull(selected.value)
        x.value = intArrayOf()
        assertTrue(empty.value)
        assertFalse(populated.value)
        assertEquals(0, size.value)
        assertNull(first.value)
        assertNull(last.value)
        assertNull(fixed.value)
    }

    @Test
    fun `indexed writes leave earlier arrays intact`() {
        val original = intArrayOf(1, 2)
        val x = mutableSignalOf(original)
        val other = mutableSignalOf(original.copyOf())
        val same = x.contentEquals(other)
        val list = x.toList()
        val set = x.toSet()
        assertTrue(same.value)
        x[0] = 1
        assertSame(original, x.value)
        assertFailsWith<IndexOutOfBoundsException> { x[-1] = original[0] }
        x[0] = 2
        assertFalse(same.value)
        assertEquals(1, original[0])
        assertEquals(listOf(2, 2), list.value)
        assertEquals(setOf(2), set.value)
        other[0] = 2
        assertTrue(same.value)
    }

    @Test
    fun `numeric reductions follow changes and handle empty arrays`() {
        val x = mutableSignalOf(intArrayOf(2, 1))
        val sum = x.sum()
        val average = x.average()
        val min = x.minOrNull()
        val max = x.maxOrNull()
        assertEquals(3, sum.value)
        assertEquals(1.5, average.value)
        assertEquals(1, min.value)
        assertEquals(2, max.value)
        x.value = intArrayOf()
        assertEquals(0, sum.value)
        assertTrue(average.value.isNaN())
        assertNull(min.value)
        assertNull(max.value)
    }
}
