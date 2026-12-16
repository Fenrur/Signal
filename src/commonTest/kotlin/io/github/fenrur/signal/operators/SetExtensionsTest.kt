package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class SetExtensionsTest {

    @Test
    fun `add appends to set`() {
        val signal = mutableSignalOf(setOf(1, 2))

        signal.add(3)
        assertEquals(setOf(1, 2, 3), signal.value)
    }

    @Test
    fun `remove removes from set`() {
        val signal = mutableSignalOf(setOf(1, 2, 3))

        signal.remove(2)
        assertEquals(setOf(1, 3), signal.value)
    }

    @Test
    fun `clearSet empties set`() {
        val signal = mutableSignalOf(setOf(1, 2, 3))

        signal.clearSet()
        assertTrue(signal.value.isEmpty())
    }

    @Test
    fun `set operations preserve membership with fixed operands`() {
        val items = mutableSignalOf(setOf(1, 2))
        val other = setOf(2, 3)
        assertEquals(setOf(1, 2, 3), (items union other).value)
        assertEquals(setOf(2), (items intersect other).value)
        assertEquals(setOf(1), (items subtract other).value)
        assertEquals(setOf(1, 2, 3), (items + other).value)
        assertEquals(setOf(1), (items - other).value)
        assertEquals(setOf(1, 3), items.symmetricDifference(other).value)
        assertFalse(items.isSubsetOf(other).value)
        assertTrue(items.isDisjoint(emptySet()).value)
        assertTrue(items.containsAll(setOf(1)).value)
        assertEquals(2, items.size().value)
    }

    @Test
    fun `set operations observe changes on either side`() {
        val items = mutableSignalOf(setOf(1, 2))
        val other = mutableSignalOf(setOf(2, 3))
        val union = items union other
        val intersection = items intersect other
        val difference = items subtract other
        val added = items + other
        val removed = items - other
        val symmetric = items.symmetricDifference(other)
        val subset = items.isSubsetOf(other)
        val disjoint = items.isDisjoint(other)
        val events = mutableListOf<Set<Int>>()
        intersection.subscribe { events.add(it.getOrThrow()) }

        other.value = setOf(1, 2, 4)
        assertEquals(setOf(1, 2, 4), union.value)
        assertEquals(union.value, added.value)
        assertEquals(setOf(4), symmetric.value)
        assertTrue(subset.value)
        assertFalse(disjoint.value)
        assertTrue(difference.value.isEmpty())
        items.value = setOf(3)
        assertEquals(setOf(3), removed.value)
        assertFalse(subset.value)
        assertTrue(disjoint.value)
        assertEquals(listOf(setOf(2), setOf(1, 2), emptySet()), events)
    }

    @Test
    fun `set transformations discard duplicates and updates leave old sets intact`() {
        val original = setOf(1, 2, 3)
        val items = mutableSignalOf(original)
        assertEquals(setOf(0, 1), items.mapSet { it % 2 }.value)
        val odd = items.filterSet { it % 2 == 1 }
        items.addAll(listOf(3, 4, 5, 6))
        assertEquals(setOf(1, 3, 5), odd.value)
        items.removeAll(setOf(1, 6))
        items.removeAll { it == 3 }
        assertEquals(setOf(2, 4, 5), items.value)
        items.retainAll(listOf(2, 4, 7))
        items.retainAll { it != 2 }
        assertEquals(setOf(4), items.value)
        items.toggle(4)
        assertTrue(items.value.isEmpty())
        items.toggle(7)
        assertEquals(setOf(7), items.value)
        assertEquals(setOf(1, 2, 3), original)
    }

    @Test
    fun `orEmpty switches between missing and present values`() {
        val source = mutableSignalOf<Set<Int>?>(null)
        val current = source.orEmpty()
        assertTrue(current.value.isEmpty())
        val data = setOf(2)
        source.value = data
        assertEquals(data.toList(), current.value.toList())
        source.value = null
        assertTrue(current.value.isEmpty())
    }

    @Test
    fun `clear publishes an empty value and leaves the original intact`() {
        val original = setOf(2)
        val source = mutableSignalOf<Set<Int>>(original)
        source.clear()
        assertTrue(source.value.isEmpty())
        assertTrue(original.isNotEmpty())
    }
}
