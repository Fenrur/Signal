package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class CollectionExtensionsTest {
    @Test
    fun `size indices and emptiness follow collection replacements`() {
        val items = mutableSignalOf<Collection<String>>(emptyList())
        val size = items.size()
        val indices = items.indices()
        val empty = items.isEmpty()
        val nonEmpty = items.isNotEmpty()
        assertTrue(indices.value.isEmpty())
        assertTrue(empty.value)
        assertFalse(nonEmpty.value)

        items.value = setOf("a", "b")
        assertEquals(2, size.value)
        assertEquals(0..1, indices.value)
        assertFalse(empty.value)
        assertTrue(nonEmpty.value)
    }

    @Test
    fun `membership observes both the search input and the collection`() {
        val items = mutableSignalOf<Collection<Int>>(listOf(1, 2))
        val element = mutableSignalOf(2)
        val subset = mutableSignalOf(listOf(2, 3))
        val present = items.contains(element)
        val containsAll = items.containsAll(subset)
        val events = mutableListOf<Boolean>()
        present.subscribe { events.add(it.getOrThrow()) }
        assertFalse(items.contains(3).value)
        assertTrue(items.containsAll(emptyList()).value)
        assertFalse(containsAll.value)
        element.value = 3
        items.add(3)
        assertTrue(containsAll.value)
        subset.value = listOf(4)
        assertFalse(containsAll.value)
        assertEquals(listOf(true, false, true), events)
    }

    @Test
    fun `collection updates preserve order duplicates and previous snapshots`() {
        val original = listOf(1, 2, 1)
        val items = mutableSignalOf<Collection<Int>>(original)
        items.add(3)
        items.addAll(listOf(4, 5))
        items.remove(1)
        assertEquals(listOf(2, 1, 3, 4, 5), items.value.toList())
        items.removeAll(listOf(2, 4))
        items.retainAll(listOf(1, 5))
        assertEquals(listOf(1, 5), items.value.toList())
        items.removeAll { it < 5 }
        assertEquals(listOf(5), items.value.toList())
        items.clearCollection()
        assertTrue(items.value.isEmpty())
        assertEquals(listOf(1, 2, 1), original)
    }

    @Test
    fun `orEmpty switches between missing and present values`() {
        val source = mutableSignalOf<Collection<Int>?>(null)
        val current = source.orEmpty()
        assertTrue(current.value.isEmpty())
        val data = listOf(2)
        source.value = data
        assertEquals(data.toList(), current.value.toList())
        source.value = null
        assertTrue(current.value.isEmpty())
    }

    @Test
    fun `clear publishes an empty value and leaves the original intact`() {
        val original = listOf(2)
        val source = mutableSignalOf<Collection<Int>>(original)
        source.clear()
        assertTrue(source.value.isEmpty())
        assertTrue(original.isNotEmpty())
    }
}
