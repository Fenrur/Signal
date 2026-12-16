package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class PairExtensionsTest {

    @Test
    fun `destructured components and transforms stay connected`() {
        val x = mutableSignalOf(1 to "a")
        val (number, name) = x
        val sized = x.mapSecond { it.length }
        val swapped = x.swap()
        assertEquals(1, x.first().value)
        assertEquals("a", x.second().value)
        assertEquals(1 to 1, sized.value)
        x.value = 2 to "new"
        assertEquals(2, number.value)
        assertEquals("new", name.value)
        assertEquals("new" to 2, swapped.value)
        assertEquals(listOf(2, 3), sized.toList().value)
        assertEquals("2" to "new", x.mapFirst { it.toString() }.value)
    }
}
