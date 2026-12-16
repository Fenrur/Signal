package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class DoubleArrayExtensionsTest {

    @Test
    fun `indexed reads track both signals and handle empty arrays`() {
        val x = mutableSignalOf(doubleArrayOf(1.0, 2.0))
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
        assertEquals(1.0, first.value)
        assertEquals(2.0, last.value)
        assertEquals(2.0, fixed.value)
        assertEquals(1.0, selected.value)
        index.value = 1
        assertEquals(2.0, selected.value)
        index.value = -1
        assertNull(selected.value)
        x.value = doubleArrayOf()
        assertTrue(empty.value)
        assertFalse(populated.value)
        assertEquals(0, size.value)
        assertNull(first.value)
        assertNull(last.value)
        assertNull(fixed.value)
    }

    @Test
    fun `indexed writes leave earlier arrays intact`() {
        val original = doubleArrayOf(1.0, 2.0)
        val x = mutableSignalOf(original)
        val other = mutableSignalOf(original.copyOf())
        val same = x.contentEquals(other)
        val list = x.toList()
        val set = x.toSet()
        assertTrue(same.value)
        x[0] = 1.0
        assertSame(original, x.value)
        assertFailsWith<IndexOutOfBoundsException> { x[-1] = original[0] }
        x[0] = 2.0
        assertFalse(same.value)
        assertEquals(1.0, original[0])
        assertEquals(listOf(2.0, 2.0), list.value)
        assertEquals(setOf(2.0), set.value)
        other[0] = 2.0
        assertTrue(same.value)
    }

    @Test
    fun `numeric reductions follow changes and handle empty arrays`() {
        val x = mutableSignalOf(doubleArrayOf(2.0, 1.0))
        val sum = x.sum()
        val average = x.average()
        val min = x.minOrNull()
        val max = x.maxOrNull()
        assertEquals(3.0, sum.value)
        assertEquals(1.5, average.value)
        assertEquals(1.0, min.value)
        assertEquals(2.0, max.value)
        x.value = doubleArrayOf()
        assertEquals(0.0, sum.value)
        assertTrue(average.value.isNaN())
        assertNull(min.value)
        assertNull(max.value)
    }
}
