package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class RegexExtensionsTest {

    @Test
    fun `regex queries follow changes to the pattern and input`() {
        val regex = mutableSignalOf(Regex("[0-9]+"))
        val text = mutableSignalOf("a")
        val pattern = regex.pattern()
        val contains = regex.containsMatchIn("a1")
        val dynamic = regex.containsMatchIn(text)
        val first = regex.findText("a12b3")
        val all = regex.findAllText("a12b3")
        assertTrue(contains.value)
        assertFalse(dynamic.value)
        assertEquals("12", first.value)
        assertEquals(listOf("12", "3"), all.value)
        text.value = "3"
        assertTrue(dynamic.value)
        regex.value = Regex("z")
        assertEquals("z", pattern.value)
        assertFalse(contains.value)
        assertFalse(dynamic.value)
        assertNull(first.value)
        assertTrue(all.value.isEmpty())
    }
}
