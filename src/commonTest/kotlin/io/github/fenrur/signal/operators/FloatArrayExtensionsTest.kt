package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class FloatArrayExtensionsTest {

    @Test
    fun `indexed reads track both signals and handle empty arrays`() {
        val x = mutableSignalOf(floatArrayOf(1f, 2f))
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
        assertEquals(1f, first.value)
        assertEquals(2f, last.value)
        assertEquals(2f, fixed.value)
        assertEquals(1f, selected.value)
        index.value = 1
        assertEquals(2f, selected.value)
        index.value = -1
        assertNull(selected.value)
        x.value = floatArrayOf()
        assertTrue(empty.value)
        assertFalse(populated.value)
        assertEquals(0, size.value)
        assertNull(first.value)
        assertNull(last.value)
        assertNull(fixed.value)
    }

    @Test
    fun `indexed writes leave earlier arrays intact`() {
        val original = floatArrayOf(1f, 2f)
        val x = mutableSignalOf(original)
        val other = mutableSignalOf(original.copyOf())
        val same = x.contentEquals(other)
        val list = x.toList()
        val set = x.toSet()
        assertTrue(same.value)
        x[0] = 1f
        assertSame(original, x.value)
        assertFailsWith<IndexOutOfBoundsException> { x[-1] = original[0] }
        x[0] = 2f
        assertFalse(same.value)
        assertEquals(1f, original[0])
        assertEquals(listOf(2f, 2f), list.value)
        assertEquals(setOf(2f), set.value)
        other[0] = 2f
        assertTrue(same.value)
    }

    @Test
    fun `numeric reductions follow changes and handle empty arrays`() {
        val x = mutableSignalOf(floatArrayOf(2f, 1f))
        val sum = x.sum()
        val average = x.average()
        val min = x.minOrNull()
        val max = x.maxOrNull()
        assertEquals(3f, sum.value)
        assertEquals(1.5, average.value)
        assertEquals(1f, min.value)
        assertEquals(2f, max.value)
        x.value = floatArrayOf()
        assertEquals(0f, sum.value)
        assertTrue(average.value.isNaN())
        assertNull(min.value)
        assertNull(max.value)
    }
}
