package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class ULongRangeExtensionsTest {

    @Test
    fun `membership and progressions react to both inputs`() {
        val range = mutableSignalOf(1uL..3uL)
        val x = mutableSignalOf(1uL)
        val contains = range.contains(x)
        val fixed = range.contains(3uL)
        val stepped = range step 2L
        val reversed = range.reversed()
        assertTrue(contains.value)
        assertTrue(fixed.value)
        assertEquals(listOf(1uL, 3uL), stepped.value.toList())
        assertEquals(listOf(3uL, 2uL, 1uL), reversed.value.toList())
        x.value = 4uL
        assertFalse(contains.value)
        range.value = 4uL..4uL
        assertTrue(contains.value)
        assertFalse(fixed.value)
        assertEquals(listOf(4uL), stepped.value.toList())
        range.value = 3uL..1uL
        assertTrue(reversed.value.none())
    }
}
