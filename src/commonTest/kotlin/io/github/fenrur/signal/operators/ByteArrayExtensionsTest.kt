package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class ByteArrayExtensionsTest {

    @Test
    fun `indexed reads track both signals and handle empty arrays`() {
        val x = mutableSignalOf(byteArrayOf(1.toByte(), 2.toByte()))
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
        assertEquals(1.toByte(), first.value)
        assertEquals(2.toByte(), last.value)
        assertEquals(2.toByte(), fixed.value)
        assertEquals(1.toByte(), selected.value)
        index.value = 1
        assertEquals(2.toByte(), selected.value)
        index.value = -1
        assertNull(selected.value)
        x.value = byteArrayOf()
        assertTrue(empty.value)
        assertFalse(populated.value)
        assertEquals(0, size.value)
        assertNull(first.value)
        assertNull(last.value)
        assertNull(fixed.value)
    }

    @Test
    fun `indexed writes leave earlier arrays intact`() {
        val original = byteArrayOf(1.toByte(), 2.toByte())
        val x = mutableSignalOf(original)
        val other = mutableSignalOf(original.copyOf())
        val same = x.contentEquals(other)
        val list = x.toList()
        val set = x.toSet()
        assertTrue(same.value)
        x[0] = 1.toByte()
        assertSame(original, x.value)
        assertFailsWith<IndexOutOfBoundsException> { x[-1] = original[0] }
        x[0] = 2.toByte()
        assertFalse(same.value)
        assertEquals(1.toByte(), original[0])
        assertEquals(listOf(2.toByte(), 2.toByte()), list.value)
        assertEquals(setOf(2.toByte()), set.value)
        other[0] = 2.toByte()
        assertTrue(same.value)
    }

    @Test
    fun `numeric reductions follow changes and handle empty arrays`() {
        val x = mutableSignalOf(byteArrayOf(2.toByte(), 1.toByte()))
        val sum = x.sum()
        val average = x.average()
        val min = x.minOrNull()
        val max = x.maxOrNull()
        assertEquals(3, sum.value)
        assertEquals(1.5, average.value)
        assertEquals(1.toByte(), min.value)
        assertEquals(2.toByte(), max.value)
        x.value = byteArrayOf()
        assertEquals(0, sum.value)
        assertTrue(average.value.isNaN())
        assertNull(min.value)
        assertNull(max.value)
    }

    @Test
    fun `decodes UTF-8 bytes`() {
        val x = mutableSignalOf("été".encodeToByteArray())
        val decoded = x.decodeToString()
        assertEquals("été", decoded.value)
        x.value = byteArrayOf()
        assertEquals("", decoded.value)
    }
}
