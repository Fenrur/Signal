package io.github.fenrur.signal.operators

import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class StringExtensionsTest {

    @Test
    fun `plus String concatenates signals`() {
        val a = DefaultMutableSignal("Hello")
        val b = DefaultMutableSignal(" World")
        val result = a + b

        assertEquals("Hello World", result.value)
    }

    @Test
    fun `isEmpty String returns true for empty`() {
        val source = DefaultMutableSignal("")
        val result = source.isEmpty()

        assertTrue(result.value)

        source.value = "hello"
        assertFalse(result.value)
    }

    @Test
    fun `isNotEmpty String returns true for non-empty`() {
        val source = DefaultMutableSignal("hello")
        val result = source.isNotEmpty()

        assertTrue(result.value)

        source.value = ""
        assertFalse(result.value)
    }

    @Test
    fun `isBlank returns true for blank strings`() {
        val source = DefaultMutableSignal("   ")
        val result = source.isBlank()

        assertTrue(result.value)

        source.value = "hello"
        assertFalse(result.value)
    }

    @Test
    fun `isNotBlank returns true for non-blank strings`() {
        val source = DefaultMutableSignal("hello")
        val result = source.isNotBlank()

        assertTrue(result.value)

        source.value = "   "
        assertFalse(result.value)
    }

    @Test
    fun `length returns string length`() {
        val source = DefaultMutableSignal("hello")
        val result = source.length()

        assertEquals(5, result.value)

        source.value = "hi"
        assertEquals(2, result.value)
    }

    @Test
    fun `trim removes whitespace`() {
        val source = DefaultMutableSignal("  hello  ")
        val result = source.trim()

        assertEquals("hello", result.value)
    }

    @Test
    fun `uppercase converts to uppercase`() {
        val source = DefaultMutableSignal("hello")
        val result = source.uppercase()

        assertEquals("HELLO", result.value)
    }

    @Test
    fun `lowercase converts to lowercase`() {
        val source = DefaultMutableSignal("HELLO")
        val result = source.lowercase()

        assertEquals("hello", result.value)
    }

    @Test
    fun `append adds suffix to string`() {
        val signal = mutableSignalOf("Hello")

        signal.append(" World")
        assertEquals("Hello World", signal.value)
    }

    @Test
    fun `prepend adds prefix to string`() {
        val signal = mutableSignalOf("World")

        signal.prepend("Hello ")
        assertEquals("Hello World", signal.value)
    }

    @Test
    fun `clear empties string`() {
        val signal = mutableSignalOf("Hello")

        signal.clear()
        assertTrue(signal.value.isEmpty())
    }

    @Test
    fun `decoration and padding follow the current text`() {
        val x = mutableSignalOf<String?>(null)
        val text = x.orEmpty()
        val title = text.ifBlank("n/a") + "!"
        val trimmed = listOf(text.trimStart(), text.trimEnd())
        val padded = listOf(text.padStart(3, '0'), text.padEnd(3, '.'))
        assertEquals("n/a!", title.value)
        assertEquals("", text.value)
        x.value = " ab "
        assertEquals(listOf("ab ", " ab"), trimmed.map { it.value })
        x.value = "x"
        assertEquals("  x", text.padStart(3).value)
        assertEquals("x  ", text.padEnd(3).value)
        assertEquals("x!", title.value)
        assertEquals(listOf("00x", "x.."), padded.map { it.value })
    }

    @Test
    fun `slices and delimiters preserve the standard library behavior`() {
        val x = mutableSignalOf("~ab~")
        assertEquals("ab~", x.substring(1).value)
        val stripped = listOf(x.removePrefix("~"), x.removeSuffix("~"), x.removeSurrounding("~"))
        val slices = listOf(x.reversed(), x.take(2), x.takeLast(1), x.drop(1), x.dropLast(2), x.substring(1, 3))
        val parts = listOf(x.substringBefore("."), x.substringAfter("."), x.substringBeforeLast("."), x.substringAfterLast("."))
        assertEquals(listOf("ab~", "~ab", "ab"), stripped.map { it.value })
        assertEquals(listOf("~ba~", "~a", "~", "ab~", "~a", "ab"), slices.map { it.value })
        assertEquals(List(4) { "~ab~" }, parts.map { it.value })
        x.value = "a.b.c"
        assertEquals(listOf("a", "b.c", "a.b", "c"), parts.map { it.value })
        x.value = ""
        assertFailsWith<IndexOutOfBoundsException> { slices.last().value }
        assertFailsWith<IndexOutOfBoundsException> { x.substring(-1) }
        assertFailsWith<IndexOutOfBoundsException> { x.substring(2, 1) }
        x.value = "xyz"
        assertEquals("yz", slices.last().value)
    }

    @Test
    fun `replacement splitting and character mapping observe changes`() {
        val x = mutableSignalOf("a1,a2")
        val digits = Regex("[0-9]")
        assertEquals("a1,a2", x.replace("A", "b").value)
        assertEquals(listOf("a", ",a", ""), x.split(digits).value)
        val renamed = x.replace("A", "b", ignoreCase = true)
        val hidden = x.replace(digits, "#")
        val commas = x.split(",")
        val pieces = x.split(digits, limit = 2)
        val lines = x.lines()
        val numbers = x.filterChars { it.isDigit() }.mapChars { it.digitToInt() }
        assertEquals("b1,b2", renamed.value)
        assertEquals("a#,a#", hidden.value)
        assertEquals(listOf("a1", "a2"), commas.value)
        assertEquals(listOf("a", ",a2"), pieces.value)
        assertEquals(listOf(1, 2), numbers.value)
        x.value = "a\r\nb\nc"
        assertEquals(listOf("a", "b", "c"), lines.value)
        assertTrue(numbers.value.isEmpty())
    }

    @Test
    fun `invalid input becomes null and parsing recovers`() {
        val x = mutableSignalOf("zz")
        val int = x.toIntOrNull(16)
        val long = x.toLongOrNull()
        val float = x.toFloatOrNull()
        val double = x.toDoubleOrNull()
        val boolean = x.toBooleanStrictOrNull()
        val bytes = x.encodeToByteArray()
        assertTrue(listOf(int, long, float, double, boolean).all { it.value == null })
        x.value = "10"
        assertEquals(10, x.toIntOrNull().value)
        assertEquals(16, int.value)
        assertEquals(10L, long.value)
        assertEquals(10f, float.value)
        assertEquals(10.0, double.value)
        x.value = "true"
        assertTrue(boolean.value == true)
        x.value = "été"
        assertContentEquals("été".encodeToByteArray(), bytes.value)
    }
}
