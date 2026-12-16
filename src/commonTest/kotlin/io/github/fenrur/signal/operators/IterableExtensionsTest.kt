package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class IterableExtensionsTest {
    @Test
    fun `iterables support membership and stable ordering without requiring a list`() {
        val items = mutableSignalOf<Iterable<Int>>(listOf(20, 1, 1, 3))
        val needle = mutableSignalOf(2)
        val present = items.contains(needle)
        assertFalse(present.value)
        needle.value = 3
        assertTrue(present.value)
        assertTrue(items.contains(20).value)
        assertEquals(listOf(20, 1, 3), items.distinct().value)
        assertEquals(listOf(3, 1, 1, 20), items.reversed().value)
        assertEquals(listOf(1, 1, 3, 20), items.sorted().value)
        assertEquals(listOf(20, 3, 1, 1), items.sortedDescending().value)
        assertEquals(listOf(1, 1, 3, 20), items.sortedBy { it.toString().length }.value)
        assertEquals(listOf(20, 1, 1, 3), items.sortedByDescending { it.toString().length }.value)
        assertEquals(listOf(20, 3, 1, 1), items.sortedWith(reverseOrder()).value)
    }

    @Test
    fun `unsigned totals widen byte and short inputs`() {
        assertEquals(300u, mutableSignalOf(listOf<UByte>(200u, 100u)).sum().value)
        assertEquals(70000u, mutableSignalOf(listOf<UShort>(60000u, 10000u)).sum().value)
        assertEquals(6u, mutableSignalOf(listOf(1u, 5u)).sum().value)
        assertEquals(7uL, mutableSignalOf(listOf(2uL, 5uL)).sum().value)
    }

    @Test
    fun `sumOf selects a numeric result from each element`() {
        val items = mutableSignalOf(listOf("abc", "de"))
        val total = items.sumOf { it.length }
        assertEquals(5, total.value)
        assertEquals(5L, items.sumOf { it.length.toLong() }.value)
        assertEquals(2.5, items.sumOf { it.length / 2.0 }.value)
        assertEquals(5u, items.sumOf { it.length.toUInt() }.value)
        assertEquals(5uL, items.sumOf { it.length.toULong() }.value)
        items.value = emptyList()
        assertEquals(0, total.value)
    }

    @Test
    fun `counts and quantifiers include empty input semantics`() {
        val items = mutableSignalOf<Iterable<Int>>(emptyList())
        val count = items.count()
        val even = items.count { it % 2 == 0 }
        val any = items.any()
        val all = items.all { it > 1 }
        val none = items.none()
        assertFalse(any.value)
        assertTrue(all.value)
        assertTrue(none.value)
        assertEquals(0, count.value)

        items.value = listOf(1, 2, 3)
        assertTrue(any.value)
        assertFalse(none.value)
        assertFalse(all.value)
        assertTrue(items.any { it == 2 }.value)
        assertTrue(items.none { it < 0 }.value)
        assertEquals(3, count.value)
        assertEquals(1, even.value)
    }

    @Test
    fun `searches follow the first last and unique matching elements`() {
        val items = mutableSignalOf<Iterable<Int>>(listOf(1, 2, 3, 4))
        assertEquals(1, items.firstOrNull().value)
        assertEquals(4, items.lastOrNull().value)
        assertEquals(2, items.firstOrNull { it % 2 == 0 }.value)
        assertEquals(3, items.lastOrNull { it % 2 == 1 }.value)
        assertEquals(2, items.find { it > 1 }.value)
        assertEquals(3, items.findLast { it < 4 }.value)
        assertEquals(1, items.indexOfFirst { it > 1 }.value)
        assertEquals(2, items.indexOfLast { it < 4 }.value)
        val unique = items.singleOrNull()
        assertNull(unique.value)
        assertEquals(4, items.singleOrNull { it > 3 }.value)
        items.value = listOf(7)
        assertEquals(7, unique.value)
        items.value = emptyList()
        assertNull(unique.value)
        assertNull(items.find { true }.value)
    }

    @Test
    fun `search and index operands can change independently`() {
        val items = mutableSignalOf<Iterable<Int>>(listOf(2, 3, 2))
        val operand = mutableSignalOf(2)
        val first = items.indexOf(operand)
        val last = items.lastIndexOf(operand)
        val element = items.elementAtOrNull(operand)
        assertEquals(0, items.indexOf(2).value)
        assertEquals(2, items.lastIndexOf(2).value)
        assertNull(items.elementAtOrNull(-1).value)
        assertEquals(0, first.value)
        assertEquals(2, last.value)
        assertEquals(2, element.value)
        operand.value = 3
        assertEquals(1, first.value)
        assertEquals(1, last.value)
        assertNull(element.value)
        items.value = emptyList()
        assertEquals(-1, first.value)
    }

    @Test
    fun `element transforms coexist with signal transforms`() {
        val items = mutableSignalOf(listOf(1, 2, 3))
        assertEquals(listOf(2, 4, 6), items.mapElements { it * 2 }.value)
        assertEquals(listOf(1, 3), items.mapNotNullElements { n -> n.takeIf { it % 2 == 1 } }.value)
        assertEquals(listOf(1, -1, 2, -2, 3, -3), items.flatMapElements { listOf(it, -it) }.value)
        assertEquals(listOf(2, 3), items.filterElements { it > 1 }.value)
        assertEquals(listOf(1, 3), items.filterNot { it == 2 }.value)
        assertEquals(listOf(1, 3), mutableSignalOf(listOf(1, null, 3)).filterNotNullElements().value)
        assertEquals(listOf(1, 3, 5), items.mapIndexed { i, n -> i + n }.value)
        assertEquals(listOf(1, 3), items.filterIndexed { i, _ -> i % 2 == 0 }.value)
        assertEquals(listOf(1, 3) to listOf(2), items.partition { it % 2 == 1 }.value)
        assertEquals(listOf(1, 2), items.distinctBy { it % 2 }.value)
        assertEquals(3, items.map { it.size }.value)
        assertEquals(items.value, items.filter { it.size == 3 }.value)
    }

    @Test
    fun `slicing chunking and sliding windows follow Kotlin bounds`() {
        val items = mutableSignalOf<Iterable<Int>>(1..4)
        assertEquals(listOf(listOf(1, 2, 3), listOf(2, 3, 4)), items.windowed(3).value)
        assertEquals("1, 2, 3, 4", items.joinToString().value)
        assertEquals(listOf(1, 2), items.take(2).value)
        assertEquals(listOf(3, 4), items.drop(2).value)
        assertEquals(listOf(1), items.takeWhile { it < 2 }.value)
        assertEquals(listOf(2, 3, 4), items.dropWhile { it < 2 }.value)
        assertEquals(listOf(listOf(1, 2, 3), listOf(4)), items.chunked(3).value)
        val windows = items.windowed(3, step = 2, partialWindows = true)
        assertEquals(listOf(listOf(1, 2, 3), listOf(3, 4)), windows.value)
        assertFailsWith<IllegalArgumentException> { items.chunked(0) }
        assertFailsWith<IllegalArgumentException> { items.windowed(1, step = 0) }
    }

    @Test
    fun `zip truncates to the shorter input and tracks replacements`() {
        val items = mutableSignalOf(listOf(1, 2, 4))
        val labels = mutableSignalOf(listOf("A"))
        val pairs = items.zip(labels)
        assertEquals(listOf(1 to "X"), items.zip(listOf("X")).value)
        assertEquals(listOf(1 to "A"), pairs.value)
        labels.value = listOf("B", "C")
        assertEquals(listOf(1 to "B", 2 to "C"), pairs.value)
        assertEquals(listOf(1 to 2, 2 to 4), items.zipWithNext().value)
        assertEquals(listOf(1, 2), items.zipWithNext { a, b -> b - a }.value)
    }

    @Test
    fun `grouping keeps collisions while indexing uses the last matching item`() {
        val items = mutableSignalOf(listOf("a", "b", "cc"))
        val groups = items.groupBy { it.length }
        val transformed = items.groupBy({ it.length }) { it.uppercase() }
        val indexed = items.associateBy { it.length }
        assertEquals(mapOf(1 to listOf("a", "b"), 2 to listOf("cc")), groups.value)
        assertEquals(listOf("A", "B"), transformed.value[1])
        assertEquals(mapOf(1 to "b", 2 to "cc"), indexed.value)
        assertEquals(mapOf(1 to "B", 2 to "CC"), items.associateBy({ it.length }) { it.uppercase() }.value)
        assertEquals(indexed.value, items.associate { it.length to it }.value)
        assertEquals(mapOf("a" to 1, "b" to 1, "cc" to 2), items.associateWith { it.length }.value)
        items.value = listOf("x")
        assertEquals(mapOf(1 to listOf("x")), groups.value)
        assertEquals(mapOf(1 to "x"), indexed.value)
    }

    @Test
    fun `collection conversions preserve encounter order`() {
        val items = mutableSignalOf<Iterable<Int>>(listOf(2, 1, 2))
        assertEquals(listOf(2, 1, 2), items.toList().value)
        assertEquals(setOf(2, 1), items.toSet().value)
        assertEquals("[2|1|2]", items.joinToString("|", "[", "]").value)
        val pairs = mutableSignalOf(listOf(1 to "a", 1 to "b", 2 to "c"))
        assertEquals(mapOf(1 to "b", 2 to "c"), pairs.toMap().value)
    }

    @Test
    fun `fold reduction and extrema operate on one snapshot at a time`() {
        val items = mutableSignalOf(listOf("bb", "a", "ccc"))
        val folded = items.fold("!") { acc, item -> acc + item }
        val reduced = items.reduceOrNull { a, b -> a + b }
        val minimum = items.minOrNull()
        val maximum = items.maxOrNull()
        assertEquals("!bbaccc", folded.value)
        assertEquals("bbaccc", reduced.value)
        assertEquals("a", minimum.value)
        assertEquals("ccc", maximum.value)
        assertEquals("a", items.minByOrNull { it.length }.value)
        assertEquals("ccc", items.maxByOrNull { it.length }.value)
        assertEquals(1, items.minOfOrNull { it.length }.value)
        assertEquals(3, items.maxOfOrNull { it.length }.value)
        items.value = emptyList()
        assertEquals("!", folded.value)
        assertNull(reduced.value)
        assertNull(minimum.value)
        assertNull(maximum.value)
    }

    @Test
    fun `numeric aggregations cover the signed primitive types and empty inputs`() {
        val bytes = mutableSignalOf(listOf<Byte>(100, 110))
        val shorts = mutableSignalOf(listOf<Short>(1, 2))
        val ints = mutableSignalOf(listOf(3, 4))
        val longs = mutableSignalOf(listOf(5L, 6L))
        val floats = mutableSignalOf(listOf(7f, 8f))
        val doubles = mutableSignalOf(listOf(9.0, 10.0))
        assertEquals(210, bytes.sum().value)
        assertEquals(105.0, bytes.average().value)
        assertEquals(3, shorts.sum().value)
        assertEquals(1.5, shorts.average().value)
        val sum = ints.sum()
        val average = ints.average()
        assertEquals(7, sum.value)
        assertEquals(3.5, average.value)
        assertEquals(11L, longs.sum().value)
        assertEquals(5.5, longs.average().value)
        assertEquals(15f, floats.sum().value)
        assertEquals(7.5, floats.average().value)
        assertEquals(19.0, doubles.sum().value)
        assertEquals(9.5, doubles.average().value)
        ints.value = emptyList()
        assertEquals(0, sum.value)
        assertTrue(average.value.isNaN())
    }

    @Test
    fun `updates accept non-list iterables and preserve earlier snapshots`() {
        val original = 1..3
        val items = mutableSignalOf<Iterable<Int>>(original)
        items.add(4)
        items.addAll(5..6)
        items.remove(1)
        items.removeAll { it % 2 != 0 }
        items.replaceAll { it * 2 }
        assertEquals(listOf(4, 8, 12), items.value.toList())
        items.clearIterable()
        assertFalse(items.value.any())
        assertEquals(listOf(1, 2, 3), original.toList())
    }

    @Test
    fun `orEmpty switches between missing and present values`() {
        val source = mutableSignalOf<Iterable<Int>?>(null)
        val current = source.orEmpty()
        assertTrue(current.value.none())
        val data = listOf(2)
        source.value = data
        assertEquals(data.toList(), current.value.toList())
        source.value = null
        assertTrue(current.value.none())
    }

    @Test
    fun `clear publishes an empty value and leaves the original intact`() {
        val original = listOf(2)
        val source = mutableSignalOf<Iterable<Int>>(original)
        source.clear()
        assertTrue(source.value.none())
        assertTrue(original.isNotEmpty())
    }
}
