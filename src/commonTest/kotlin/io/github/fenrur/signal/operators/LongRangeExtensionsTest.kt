package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class LongRangeExtensionsTest {

    @Test
    fun `membership and progressions react to both inputs`() {
        val range = mutableSignalOf(1L..3L)
        val x = mutableSignalOf(1L)
        val contains = range.contains(x)
        val fixed = range.contains(3L)
        val stepped = range step 2L
        val reversed = range.reversed()
        assertTrue(contains.value)
        assertTrue(fixed.value)
        assertEquals(listOf(1L, 3L), stepped.value.toList())
        assertEquals(listOf(3L, 2L, 1L), reversed.value.toList())
        x.value = 4L
        assertFalse(contains.value)
        range.value = 4L..4L
        assertTrue(contains.value)
        assertFalse(fixed.value)
        assertEquals(listOf(4L), stepped.value.toList())
        range.value = 3L..1L
        assertTrue(reversed.value.none())
    }
}
