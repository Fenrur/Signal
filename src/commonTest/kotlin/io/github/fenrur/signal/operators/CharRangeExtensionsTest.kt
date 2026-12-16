package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class CharRangeExtensionsTest {

    @Test
    fun `membership and progressions react to both inputs`() {
        val range = mutableSignalOf('a'..'c')
        val x = mutableSignalOf('a')
        val contains = range.contains(x)
        val fixed = range.contains('c')
        val stepped = range step 2
        val reversed = range.reversed()
        assertTrue(contains.value)
        assertTrue(fixed.value)
        assertEquals(listOf('a', 'c'), stepped.value.toList())
        assertEquals(listOf('c', 'b', 'a'), reversed.value.toList())
        x.value = 'd'
        assertFalse(contains.value)
        range.value = 'd'..'d'
        assertTrue(contains.value)
        assertFalse(fixed.value)
        assertEquals(listOf('d'), stepped.value.toList())
        range.value = 'c'..'a'
        assertTrue(reversed.value.none())
    }
}
