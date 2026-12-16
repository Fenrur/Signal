package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class CharSequenceExtensionsTest {

    @Test
    fun `character queries handle empty and blank sequences`() {
        val x = mutableSignalOf<CharSequence>("")
        val status = listOf(x.isEmpty(), x.isNotEmpty(), x.isBlank(), x.isNotBlank())
        val length = x.length()
        val index = mutableSignalOf(-1)
        val characters = listOf(x.firstOrNull(), x.lastOrNull(), x.getOrNull(1), x.getOrNull(index))
        assertEquals(listOf(true, false, true, false), status.map { it.value })
        assertEquals(listOf(null, null, null, null), characters.map { it.value })
        x.value = " "
        assertEquals(listOf(false, true, true, false), status.map { it.value })
        x.value = "abc"
        assertEquals(3, length.value)
        assertEquals(listOf(false, true, false, true), status.map { it.value })
        assertEquals(listOf('a', 'c', 'b', null), characters.map { it.value })
        index.value = 2
        assertEquals('c', characters.last().value)
    }

    @Test
    fun `searches observe the text and the search term`() {
        val x = mutableSignalOf("BaBa")
        val term = mutableSignalOf("ba")
        assertFalse(x.contains("ba").value)
        assertTrue(x.startsWith("Ba").value)
        assertFalse(x.startsWith(term).value)
        assertFalse(x.endsWith(term).value)
        val constant = listOf(x.startsWith("BA", true), x.endsWith("a"), x.contains("ab", true))
        val dynamic = listOf(x.startsWith(term, true), x.endsWith(term, true), x.contains(term))
        val positions = listOf(x.indexOf("Ba"), x.lastIndexOf("ba", ignoreCase = true), x.count { it == 'a' })
        assertEquals(listOf(true, true, true), constant.map { it.value })
        assertEquals(listOf(true, true, false), dynamic.map { it.value })
        assertEquals(listOf(0, 2, 2), positions.map { it.value })
        term.value = "aB"
        assertEquals(listOf(false, false, true), dynamic.map { it.value })
        x.value = "x"
        assertEquals(listOf(false, false, false), constant.map { it.value })
        assertEquals(listOf(-1, -1, 0), positions.map { it.value })
    }

    @Test
    fun `matching uses the entire string and the current pattern`() {
        val x = mutableSignalOf("abc")
        val regex = mutableSignalOf(Regex("a"))
        val fixed = x.matches(Regex("[a-z]+"))
        val dynamic = x.matches(regex)
        assertTrue(fixed.value)
        assertFalse(dynamic.value)
        regex.value = Regex("a.*")
        assertTrue(dynamic.value)
        x.value = "123"
        assertFalse(fixed.value)
        assertFalse(dynamic.value)
    }
}
