package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class IntRangeExtensionsTest {

    @Test
    fun `membership and progressions react to both inputs`() {
        val range = mutableSignalOf(1..3)
        val x = mutableSignalOf(1)
        val contains = range.contains(x)
        val fixed = range.contains(3)
        val stepped = range step 2
        val reversed = range.reversed()
        assertTrue(contains.value)
        assertTrue(fixed.value)
        assertEquals(listOf(1, 3), stepped.value.toList())
        assertEquals(listOf(3, 2, 1), reversed.value.toList())
        x.value = 4
        assertFalse(contains.value)
        range.value = 4..4
        assertTrue(contains.value)
        assertFalse(fixed.value)
        assertEquals(listOf(4), stepped.value.toList())
        range.value = 3..1
        assertTrue(reversed.value.none())
    }
}
