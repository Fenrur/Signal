package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.mutableSignalOf
import java.util.Optional
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OptionalExtensionsTest {
    @Test
    fun presenceAndFallbackFollowTheContents() {
        val x = mutableSignalOf(Optional.empty<String>())
        val default = mutableSignalOf("default")
        val present = x.isPresent()
        val absent = x.isAbsent()
        val empty = x.isEmpty()
        val nullable = x.getOrNull()
        val fixed: Signal<String> = x.orElse("fixed")
        val dynamic: Signal<String> = x.orElse(default)
        val seen = mutableListOf<String>()
        dynamic.subscribe { seen.add(it.getOrThrow()) }
        assertFalse(present.value)
        assertTrue(absent.value)
        assertTrue(empty.value)
        assertNull(nullable.value)
        assertEquals("fixed", fixed.value)
        default.value = "other"
        x.value = Optional.of("value")
        assertTrue(present.value)
        assertFalse(absent.value)
        assertFalse(empty.value)
        assertEquals("value", nullable.value)
        assertEquals("value", fixed.value)
        default.value = "new"
        x.value = Optional.empty()
        assertEquals(listOf("default", "other", "value", "new"), seen)
    }

    @Test
    fun emptyOptionalsSkipMappingAndFiltering() {
        val x = mutableSignalOf(Optional.empty<String>())
        var calls = 0
        val length = x.mapOptional {
            calls++
            it.length
        }
        val parsed = x.flatMapOptional { Optional.ofNullable(it.toIntOrNull()) }
        val filtered = x.filterOptional { it.length > 1 }
        assertEquals(Optional.empty<Int>(), length.value)
        assertEquals(0, calls)
        x.value = Optional.of("x")
        assertEquals(Optional.of(1), length.value)
        assertEquals(Optional.empty<Int>(), parsed.value)
        assertEquals(Optional.empty<String>(), filtered.value)
        x.value = Optional.of("42")
        assertEquals(Optional.of(2), length.value)
        assertEquals(Optional.of(42), parsed.value)
        assertEquals(Optional.of("42"), filtered.value)
    }
}
