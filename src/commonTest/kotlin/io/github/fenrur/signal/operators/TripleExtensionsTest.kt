package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class TripleExtensionsTest {

    @Test
    fun `each triple component can change type independently`() {
        val x = mutableSignalOf(Triple(1, "a", true))
        val (number, name, flag) = x
        assertEquals(1, x.first().value)
        assertEquals("a", x.second().value)
        assertTrue(x.third().value)
        val projected = x.mapFirst { it * 2 }.mapSecond { it.length }.mapThird { if (it) 1 else 0 }
        val list = projected.toList()
        assertEquals(listOf(2, 1, 1), list.value)
        x.value = Triple(2, "abc", false)
        assertEquals(2, number.value)
        assertEquals("abc", name.value)
        assertFalse(flag.value)
        assertEquals(listOf(4, 3, 0), list.value)
    }
}
