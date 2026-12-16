package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class UIntRangeExtensionsTest {

    @Test
    fun `membership and progressions react to both inputs`() {
        val range = mutableSignalOf(1u..3u)
        val x = mutableSignalOf(1u)
        val contains = range.contains(x)
        val fixed = range.contains(3u)
        val stepped = range step 2
        val reversed = range.reversed()
        assertTrue(contains.value)
        assertTrue(fixed.value)
        assertEquals(listOf(1u, 3u), stepped.value.toList())
        assertEquals(listOf(3u, 2u, 1u), reversed.value.toList())
        x.value = 4u
        assertFalse(contains.value)
        range.value = 4u..4u
        assertTrue(contains.value)
        assertFalse(fixed.value)
        assertEquals(listOf(4u), stepped.value.toList())
        range.value = 3u..1u
        assertTrue(reversed.value.none())
    }
}
