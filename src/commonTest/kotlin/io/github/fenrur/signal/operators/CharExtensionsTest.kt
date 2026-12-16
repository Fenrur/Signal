package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class CharExtensionsTest {

    @Test
    fun `character predicates case and radix follow input`() {
        val x = mutableSignalOf('A')
        val flags = listOf(x.isDigit(), x.isLetter(), x.isLetterOrDigit(), x.isWhitespace(), x.isUpperCase(), x.isLowerCase())
        val lower = x.lowercaseChar()
        val upper = x.uppercaseChar()
        val code = x.code()
        val hex = x.digitToIntOrNull(16)
        assertEquals(listOf(false, true, true, false, true, false), flags.map { it.value })
        assertEquals('a', lower.value)
        assertEquals(65, code.value)
        assertEquals(10, hex.value)
        x.value = 'b'
        assertEquals('B', upper.value)
        x.value = '7'
        assertEquals(7, x.digitToIntOrNull().value)
        assertEquals(listOf(true, false, true, false, false, false), flags.map { it.value })
        x.value = ' '
        assertTrue(flags[3].value)
        assertNull(hex.value)
    }
}
