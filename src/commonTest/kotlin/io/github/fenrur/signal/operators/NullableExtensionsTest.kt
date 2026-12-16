package io.github.fenrur.signal.operators

import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class NullableExtensionsTest {

    @Test
    fun `filterNotNull refuses an invalid initial value`() {
        assertFailsWith<IllegalStateException> {
            mutableSignalOf<String?>(null).filterNotNull()
        }
    }

    @Test
    fun `filterNotNull filters out nulls`() {
        val source = DefaultMutableSignal<Int?>(10)
        val filtered = source.filterNotNull()

        assertEquals(10, filtered.value)

        source.value = null
        assertEquals(10, filtered.value) // retains previous

        source.value = 20
        assertEquals(20, filtered.value)
    }

    @Test
    fun `orDefault provides default for null`() {
        val source = DefaultMutableSignal<Int?>(null)
        val result = source.orDefault(42)

        assertEquals(42, result.value)

        source.value = 10
        assertEquals(10, result.value)
    }

    @Test
    fun `orDefault with signal provides default`() {
        val source = DefaultMutableSignal<Int?>(null)
        val default = DefaultMutableSignal(42)
        val result = source.orDefault(default)

        assertEquals(42, result.value)

        source.value = 10
        assertEquals(10, result.value)

        source.value = null
        default.value = 100
        assertEquals(100, result.value)
    }

    @Test
    fun `orElse is alias for orDefault`() {
        val source = DefaultMutableSignal<Int?>(null)
        val fallback = DefaultMutableSignal(42)
        val result = source.orElse(fallback)

        assertEquals(42, result.value)
    }

    @Test
    fun `isPresent returns true for non-null`() {
        val source = DefaultMutableSignal<Int?>(10)
        val result = source.isPresent()

        assertTrue(result.value)

        source.value = null
        assertFalse(result.value)
    }

    @Test
    fun `isAbsent returns true for null`() {
        val source = DefaultMutableSignal<Int?>(null)
        val result = source.isAbsent()

        assertTrue(result.value)

        source.value = 10
        assertFalse(result.value)
    }

    @Test
    fun `nullable mapping propagates absence and only evaluates the matching branch`() {
        val source = mutableSignalOf<String?>(null)
        var fallbacks = 0
        val length = source.mapPresent { it.length }
        val display = length.orElseGet { fallbacks++; -1 }
        assertNull(length.value)
        assertEquals(-1, display.value)
        source.value = "abc"
        assertEquals(3, display.value)
        assertEquals(1, fallbacks)
        source.value = null
        assertEquals(-1, display.value)
        assertEquals(2, fallbacks)
    }
}
