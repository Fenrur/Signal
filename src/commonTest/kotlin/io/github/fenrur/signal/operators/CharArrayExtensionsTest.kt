package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class CharArrayExtensionsTest {

    @Test
    fun `indexed reads track both signals and handle empty arrays`() {
        val x = mutableSignalOf(charArrayOf('a', 'b'))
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
        assertEquals('a', first.value)
        assertEquals('b', last.value)
        assertEquals('b', fixed.value)
        assertEquals('a', selected.value)
        index.value = 1
        assertEquals('b', selected.value)
        index.value = -1
        assertNull(selected.value)
        x.value = charArrayOf()
        assertTrue(empty.value)
        assertFalse(populated.value)
        assertEquals(0, size.value)
        assertNull(first.value)
        assertNull(last.value)
        assertNull(fixed.value)
    }

    @Test
    fun `indexed writes leave earlier arrays intact`() {
        val original = charArrayOf('a', 'b')
        val x = mutableSignalOf(original)
        val other = mutableSignalOf(original.copyOf())
        val same = x.contentEquals(other)
        val list = x.toList()
        val set = x.toSet()
        assertTrue(same.value)
        x[0] = 'a'
        assertSame(original, x.value)
        assertFailsWith<IndexOutOfBoundsException> { x[-1] = original[0] }
        x[0] = 'b'
        assertFalse(same.value)
        assertEquals('a', original[0])
        assertEquals(listOf('b', 'b'), list.value)
        assertEquals(setOf('b'), set.value)
        other[0] = 'b'
        assertTrue(same.value)
    }

    @Test
    fun `concatenation uses the current characters`() {
        val x = mutableSignalOf(charArrayOf('a', 'b'))
        val text = x.concatToString()
        x[1] = 'c'
        assertEquals("ac", text.value)
    }
}
