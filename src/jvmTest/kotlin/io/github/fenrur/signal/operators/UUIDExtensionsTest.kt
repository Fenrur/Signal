package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UUIDExtensionsTest {
    @Test
    fun componentsAndOrderingTrackIdentifierChanges() {
        val x = mutableSignalOf(UUID(0L, 0L))
        val y = mutableSignalOf(UUID(1L, 0L))
        val greater = x gt y
        val less = x lt y
        val nil = x.isNil()
        val most = x.mostSignificantBits()
        val least = x.leastSignificantBits()
        val variant = x.variant()
        val seen = mutableListOf<Int>()
        x.version().subscribe { seen.add(it.getOrThrow()) }
        assertTrue(nil.value)
        assertTrue(less.value)
        assertEquals(0, variant.value)
        x.value = UUID.fromString("123e4567-e89b-42d3-a456-426614174000")
        assertTrue(greater.value)
        assertFalse(less.value)
        assertFalse(nil.value)
        assertEquals(2, variant.value)
        assertEquals(x.value, UUID(most.value, least.value))
        assertEquals(listOf(0, 4), seen)
    }

    @Test
    fun timeBasedFieldsRejectOtherVersions() {
        val x = mutableSignalOf(UUID.fromString("00000001-0000-1000-8002-000000000003"))
        val timestamp = x.timestamp()
        val sequence = x.clockSequence()
        val node = x.node()
        assertEquals(1L, timestamp.value)
        assertEquals(2, sequence.value)
        assertEquals(3L, node.value)
        x.value = UUID(0L, 0L)
        assertFailsWith<UnsupportedOperationException> { timestamp.value }
        assertFailsWith<UnsupportedOperationException> { sequence.value }
        assertFailsWith<UnsupportedOperationException> { node.value }
    }
}
