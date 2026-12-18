package io.github.fenrur.signal.operators

import io.github.fenrur.signal.batch
import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class ListExtensionsTest {

    @Test
    fun `combineAll snapshots input membership and preserves duplicate positions`() {
        val a = mutableSignalOf<Int?>(null)
        val b = mutableSignalOf<Int?>(2)
        val inputs = mutableListOf(a, b, a)
        val combined = inputs.combineAll()
        inputs.clear()
        val values = mutableListOf<List<Int?>>()
        val unsubscribe = combined.subscribe { values.add(it.getOrThrow()) }
        a.value = 1
        unsubscribe()
        assertEquals(listOf(listOf(null, 2, null), listOf(1, 2, 1)), values)
    }

    @Test
    fun `combineAll handles a wide collection without nested pairwise combinations`() {
        val inputs = List(2048) { mutableSignalOf(it) }
        val combined = inputs.combineAll()
        assertEquals(inputs.indices.toList(), combined.value)
        inputs.first().value = -1
        inputs.last().value = -2
        assertEquals(inputs.map { it.value }, combined.value)
    }

    @Test
    fun `list combineAll extension`() {
        val signals = listOf(
            DefaultMutableSignal(1),
            DefaultMutableSignal(2),
            DefaultMutableSignal(3)
        )
        val combined = signals.combineAll()

        assertEquals(listOf(1, 2, 3), combined.value)
    }

    @Test
    fun `size returns list size`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val result = source.size()

        assertEquals(3, result.value)

        source.value = listOf(1)
        assertEquals(1, result.value)
    }

    @Test
    fun `isEmpty List returns true for empty list`() {
        val source = DefaultMutableSignal(emptyList<Int>())
        val result = source.isEmpty()

        assertTrue(result.value)

        source.value = listOf(1)
        assertFalse(result.value)
    }

    @Test
    fun `isNotEmpty List returns true for non-empty list`() {
        val source = DefaultMutableSignal(listOf(1, 2))
        val result = source.isNotEmpty()

        assertTrue(result.value)

        source.value = emptyList()
        assertFalse(result.value)
    }

    @Test
    fun `firstOrNull returns first element`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val result = source.firstOrNull()

        assertEquals(1, result.value)
    }

    @Test
    fun `firstOrNull returns null for empty list`() {
        val source = DefaultMutableSignal(emptyList<Int>())
        val result = source.firstOrNull()

        assertNull(result.value)
    }

    @Test
    fun `lastOrNull returns last element`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val result = source.lastOrNull()

        assertEquals(3, result.value)
    }

    @Test
    fun `lastOrNull returns null for empty list`() {
        val source = DefaultMutableSignal(emptyList<Int>())
        val result = source.lastOrNull()

        assertNull(result.value)
    }

    @Test
    fun `getOrNull returns element at index`() {
        val source = DefaultMutableSignal(listOf(10, 20, 30))
        val result = source.getOrNull(1)

        assertEquals(20, result.value)
    }

    @Test
    fun `getOrNull returns null for out of bounds`() {
        val source = DefaultMutableSignal(listOf(10, 20))
        val result = source.getOrNull(5)

        assertNull(result.value)
    }

    @Test
    fun `getOrNull with signal index`() {
        val source = DefaultMutableSignal(listOf(10, 20, 30))
        val index = DefaultMutableSignal(2)
        val result = source.getOrNull(index)

        assertEquals(30, result.value)

        index.value = 0
        assertEquals(10, result.value)
    }

    @Test
    fun `contains checks element presence`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val result = source.contains(2)

        assertTrue(result.value)
    }

    @Test
    fun `contains returns false for missing element`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val result = source.contains(5)

        assertFalse(result.value)
    }

    @Test
    fun `contains with signal element`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val element = DefaultMutableSignal(2)
        val result = source.contains(element)

        assertTrue(result.value)

        element.value = 5
        assertFalse(result.value)
    }

    @Test
    fun `filterList filters list elements`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3, 4, 5))
        val result = source.filterList { it > 2 }

        assertEquals(listOf(3, 4, 5), result.value)
    }

    @Test
    fun `mapList transforms list elements`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val result = source.mapList { it * 2 }

        assertEquals(listOf(2, 4, 6), result.value)
    }

    @Test
    fun `flatMapList flatMaps list elements`() {
        val source = DefaultMutableSignal(listOf(1, 2))
        val result = source.flatMapList { listOf(it, it * 10) }

        assertEquals(listOf(1, 10, 2, 20), result.value)
    }

    @Test
    fun `sorted sorts list ascending`() {
        val source = DefaultMutableSignal(listOf(3, 1, 4, 1, 5))
        val result = source.sorted()

        assertEquals(listOf(1, 1, 3, 4, 5), result.value)
    }

    @Test
    fun `sortedDescending sorts list descending`() {
        val source = DefaultMutableSignal(listOf(3, 1, 4, 1, 5))
        val result = source.sortedDescending()

        assertEquals(listOf(5, 4, 3, 1, 1), result.value)
    }

    @Test
    fun `sortedBy sorts by selector`() {
        data class Person(val name: String, val age: Int)
        val source = DefaultMutableSignal(
            listOf(
                Person("Bob", 30),
                Person("Alice", 25),
                Person("Charlie", 35)
            )
        )
        val result = source.sortedBy { it.age }

        assertEquals(listOf("Alice", "Bob", "Charlie"), result.value.map { it.name })
    }

    @Test
    fun `reversed reverses list`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val result = source.reversed()

        assertEquals(listOf(3, 2, 1), result.value)
    }

    @Test
    fun `take returns first n elements`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3, 4, 5))
        val result = source.take(3)

        assertEquals(listOf(1, 2, 3), result.value)
    }

    @Test
    fun `drop removes first n elements`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3, 4, 5))
        val result = source.drop(2)

        assertEquals(listOf(3, 4, 5), result.value)
    }

    @Test
    fun `distinct removes duplicates`() {
        val source = DefaultMutableSignal(listOf(1, 2, 2, 3, 1))
        val result = source.distinct()

        assertEquals(listOf(1, 2, 3), result.value)
    }

    @Test
    fun `joinToString joins elements`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val result = source.joinToString(", ")

        assertEquals("1, 2, 3", result.value)
    }

    @Test
    fun `joinToString with prefix and postfix`() {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val result = source.joinToString(", ", "[", "]")

        assertEquals("[1, 2, 3]", result.value)
    }

    @Test
    fun `add appends to list`() {
        val signal = mutableSignalOf(listOf(1, 2))

        signal.add(3)
        assertEquals(listOf(1, 2, 3), signal.value)
    }

    @Test
    fun `addAll appends multiple to list`() {
        val signal = mutableSignalOf(listOf(1))

        signal.addAll(listOf(2, 3, 4))
        assertEquals(listOf(1, 2, 3, 4), signal.value)
    }

    @Test
    fun `remove removes from list`() {
        val signal = mutableSignalOf(listOf(1, 2, 3))

        signal.remove(2)
        assertEquals(listOf(1, 3), signal.value)
    }

    @Test
    fun `removeAt removes element at index`() {
        val signal = mutableSignalOf(listOf(10, 20, 30))

        signal.removeAt(1)
        assertEquals(listOf(10, 30), signal.value)
    }

    @Test
    fun `clearList empties list`() {
        val signal = mutableSignalOf(listOf(1, 2, 3))

        signal.clearList()
        assertTrue(signal.value.isEmpty())
    }

    @Test
    fun `strict and fallback reads react to invalid indexes and recovery`() {
        val items = mutableSignalOf(listOf(10, 20, 30))
        val index = mutableSignalOf(0)
        val selected = items[index]
        val fallback = items.getOrElse(index) { -1 }
        val events = mutableListOf<Int?>()
        selected.subscribe { events.add(it.getOrNull()) }
        assertEquals(2, items.lastIndex().value)
        assertEquals(20, items[1].value)
        assertEquals(-2, items.getOrElse(-2) { it }.value)
        index.value = 3
        assertEquals(-1, fallback.value)
        assertFailsWith<IndexOutOfBoundsException> { selected.value }
        items.add(40)
        assertEquals(40, fallback.value)
        assertEquals(listOf(10, null, 40), events)
    }

    @Test
    fun `binary search preserves the insertion point for missing values`() {
        val sorted = mutableSignalOf(listOf(10, 20, 30))
        val key = mutableSignalOf(20)
        val location = sorted.binarySearch(key)
        assertEquals(2, sorted.binarySearch(30).value)
        assertEquals(1, location.value)
        key.value = 15
        assertEquals(-2, location.value)
    }

    @Test
    fun `prefix and suffix lengths track dynamic bounds`() {
        val items = mutableSignalOf(listOf(1, 2, 3))
        val n = mutableSignalOf(1)
        val prefix = items.take(n)
        val suffix = items.takeLast(n)
        val after = items.drop(n)
        val before = items.dropLast(n)
        assertEquals(listOf(1), prefix.value)
        assertEquals(listOf(3), suffix.value)
        assertEquals(listOf(2, 3), after.value)
        assertEquals(listOf(1, 2), before.value)
        assertEquals(listOf(2, 3), items.takeLast(2).value)
        assertEquals(listOf(1), items.dropLast(2).value)
        assertEquals(listOf(2, 3), items.takeLastWhile { it > 1 }.value)
        assertEquals(listOf(1), items.dropLastWhile { it > 1 }.value)
        n.value = 10
        assertEquals(items.value, prefix.value)
        assertEquals(items.value, suffix.value)
        assertTrue(before.value.isEmpty())
        assertTrue(after.value.isEmpty())
        n.value = -1
        assertFailsWith<IllegalArgumentException> { suffix.value }
    }

    @Test
    fun `slice uses inclusive ranges and subList uses an exclusive end`() {
        val items = mutableSignalOf(listOf(1, 2, 3))
        val range = mutableSignalOf(1..2)
        val start = mutableSignalOf(0)
        val end = mutableSignalOf(2)
        val sliced = items.slice(range)
        val subList = items.subList(start, end)
        assertEquals(listOf(1), items.slice(0..0).value)
        assertEquals(listOf(1), items.subList(0, 1).value)
        assertEquals(listOf(2, 3), sliced.value)
        assertEquals(listOf(1, 2), subList.value)
        start.value = 2
        range.value = IntRange.EMPTY
        assertTrue(sliced.value.isEmpty())
        assertTrue(subList.value.isEmpty())
        end.value = 3
        assertEquals(listOf(3), subList.value)
    }

    @Test
    fun `list arithmetic retains order and removes all matching elements`() {
        val items = mutableSignalOf(listOf(1, 2, 1))
        val other = mutableSignalOf(listOf(1))
        val appended = items + other
        val removed = items - other
        assertEquals(listOf(1, 2, 1, 3), (items + listOf(3)).value)
        assertEquals(listOf(2), (items - listOf(1)).value)
        assertEquals(listOf(2), removed.value)
        other.value = listOf(2, 3)
        assertEquals(listOf(1, 2, 1, 2, 3), appended.value)
        assertEquals(listOf(1, 1), removed.value)
    }

    @Test
    fun `indexed replacements and batch edits preserve previous snapshots`() {
        val original = listOf(1, 3)
        val items = mutableSignalOf(original)
        val events = mutableListOf<List<Int>>()
        val cancel = items.subscribe { events.add(it.getOrThrow()) }
        batch {
            items.add(1, 2)
            items.addAll(3, listOf(4, 5))
            items[2] = 9
            items.updateAt(0) { it * 2 }
            items.swap(2, 4)
        }
        cancel()
        assertEquals(listOf(original, listOf(2, 2, 5, 4, 9)), events)
        assertEquals(listOf(2, 2, 5, 4, 9), items.value)
        assertFailsWith<IndexOutOfBoundsException> { items[8] = 7 }
        assertEquals(listOf(2, 2, 5, 4, 9), items.value)
        items.removeAll(setOf(2))
        items.removeAll { it == 9 }
        items.retainAll(listOf(4, 5, 6))
        items.retainAll { it > 4 }
        items.replaceAll { it * 2 }
        assertEquals(listOf(10), items.value)
        assertEquals(listOf(1, 3), original)
    }

    @Test
    fun `ordering operations distinguish transformed and replaced lists`() {
        val original = listOf("a", "ccc", "bb")
        val items = mutableSignalOf(original)
        val byLength = items.sortedByDescending { it.length }
        val descending = items.sortedWith(reverseOrder())
        assertEquals(listOf("ccc", "bb", "a"), byLength.value)
        assertEquals(listOf("ccc", "bb", "a"), descending.value)
        assertEquals(original, items.value)
        items.reverse()
        assertEquals(listOf("bb", "ccc", "a"), items.value)
        items.sort()
        assertEquals(listOf("a", "bb", "ccc"), items.value)
        items.sortDescending()
        assertEquals(listOf("ccc", "bb", "a"), items.value)
        items.sortBy { it.length }
        assertEquals(listOf("a", "bb", "ccc"), items.value)
        items.sortByDescending { it.length }
        assertEquals(listOf("ccc", "bb", "a"), items.value)
        items.sortWith(naturalOrder())
        assertEquals(listOf("a", "bb", "ccc"), items.value)
        assertEquals(listOf("a", "ccc", "bb"), original)
    }

    @Test
    fun `invalid positions never mutate input or invoke the transform`() {
        val x = mutableSignalOf(listOf(1, 2))
        assertFailsWith<IndexOutOfBoundsException> { x[-1] }
        for (index in listOf(-1, 2, 3)) {
            assertFailsWith<IndexOutOfBoundsException> { x.removeAt(index) }
        }
        assertFailsWith<IndexOutOfBoundsException> { x.updateAt(2) { error("must not run") } }
        assertFailsWith<IndexOutOfBoundsException> { x.add(3, 0) }
        assertFailsWith<IndexOutOfBoundsException> { x.addAll(-1, listOf(0)) }
        assertFailsWith<IndexOutOfBoundsException> { x.swap(0, 2) }
        assertFailsWith<IndexOutOfBoundsException> { x.slice(0..2) }
        assertFailsWith<IndexOutOfBoundsException> { x.subList(1, 3) }
        assertFailsWith<IllegalArgumentException> { x.subList(2, 1) }
        assertEquals(listOf(1, 2), x.value)
        x.add(2, 3)
        assertEquals(listOf(1, 2, 3), x.value)
    }

    @Test
    fun `orEmpty switches between missing and present values`() {
        val source = mutableSignalOf<List<Int>?>(null)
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
        val source = mutableSignalOf<List<Int>>(original)
        source.clear()
        assertTrue(source.value.isEmpty())
        assertTrue(original.isNotEmpty())
    }
}
