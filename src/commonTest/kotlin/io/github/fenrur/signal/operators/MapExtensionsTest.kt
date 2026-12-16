package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class MapExtensionsTest {

    @Test
    fun `put adds entry to map`() {
        val signal = mutableSignalOf(mapOf("a" to 1))

        signal.put("b", 2)
        assertEquals(mapOf("a" to 1, "b" to 2), signal.value)
    }

    @Test
    fun `remove removes key from map`() {
        val signal = mutableSignalOf(mapOf("a" to 1, "b" to 2))

        signal.remove("a")
        assertEquals(mapOf("b" to 2), signal.value)
    }

    @Test
    fun `clearMap empties map`() {
        val signal = mutableSignalOf(mapOf("a" to 1, "b" to 2))

        signal.clearMap()
        assertTrue(signal.value.isEmpty())
    }

    @Test
    fun `queries and snapshots follow map replacements`() {
        val items = mutableSignalOf(mapOf("a" to 1, "b" to 1))
        val keys = items.keys()
        val values = items.values()
        val entries = items.entries()
        val pairs = items.toList()
        val size = items.size()
        val empty = items.isEmpty()
        val nonEmpty = items.isNotEmpty()

        assertEquals(2, size.value)
        assertEquals(setOf("a", "b"), keys.value)
        assertEquals(listOf(1, 1), values.value)
        assertEquals(items.value.entries, entries.value)
        assertEquals(listOf("a" to 1, "b" to 1), pairs.value)
        assertTrue(nonEmpty.value)
        assertTrue(items.any().value)
        assertEquals(2, items.count().value)
        items.clearMap()
        assertTrue(empty.value)
        assertTrue(items.none().value)
        assertFalse(nonEmpty.value)
        assertEquals(0, size.value)
        assertTrue(keys.value.isEmpty())
        assertTrue(values.value.isEmpty())
        assertTrue(entries.value.isEmpty())
        assertTrue(pairs.value.isEmpty())
    }

    @Test
    fun `dynamic lookup tracks changes to keys values and entries`() {
        val items = mutableSignalOf(mapOf("a" to 1, "b" to 2))
        val key = mutableSignalOf("a")
        val needle = mutableSignalOf(2)
        val lookup = items[key]
        val present = items.containsKey(key)
        val contains = items.containsValue(needle)
        val events = mutableListOf<Int?>()
        lookup.subscribe { events.add(it.getOrThrow()) }

        assertEquals(1, items["a"].value)
        assertFalse(items.containsKey("missing").value)
        assertTrue(items.containsValue(1).value)
        assertTrue(contains.value)
        key.value = "missing"
        needle.value = 3
        assertFalse(contains.value)
        assertFalse(present.value)
        items["missing"] = 3
        assertTrue(contains.value)
        assertTrue(present.value)
        assertEquals(listOf(1, null, 3), events)
    }

    @Test
    fun `defaults distinguish missing keys from null values`() {
        val items = mutableSignalOf(mapOf("empty" to null, "full" to 2))
        val key = mutableSignalOf("empty")
        val byKey = items.getOrDefault(key, -1)
        val byValue = items.getOrElse(key) { -2 }
        assertNull(items.getOrDefault("empty", -1).value)
        assertEquals(-2, items.getOrElse("empty") { -2 }.value)
        assertNull(byKey.value)
        assertEquals(-2, byValue.value)
        key.value = "missing"
        assertEquals(-1, byKey.value)
        assertEquals(-2, byValue.value)
        key.value = "full"
        assertEquals(2, byKey.value)
        assertEquals(2, byValue.value)
    }

    @Test
    fun `map transformations operate on the expected keys values or entries`() {
        val items = mutableSignalOf(mapOf("a" to 1, "ab" to 2, "c" to 3))
        assertEquals(2, items.count { it.key.length == 1 }.value)
        assertTrue(items.all { it.value > 0 }.value)
        assertTrue(items.any { it.key == "ab" }.value)
        assertTrue(items.none { it.value == 0 }.value)
        assertEquals(mapOf("ab" to 2), items.filterKeys { it.length == 2 }.value)
        assertEquals(mapOf("c" to 3), items.filterValues { it > 2 }.value)
        assertEquals(mapOf("a" to 1, "ab" to 2), items.filterEntries { (k, v) -> k.length == v }.value)
        assertEquals(mapOf(1 to 3, 2 to 2), items.mapKeys { it.key.length }.value)
        assertEquals(mapOf("a" to 2, "ab" to 4, "c" to 6), items.mapValues { it.value * 2 }.value)
        assertEquals(listOf("a1", "ab2", "c3"), items.mapEntries { it.key + it.value }.value)
    }

    @Test
    fun `map arithmetic handles overwritten values and missing keys`() {
        val items = mutableSignalOf(mapOf("a" to 1))
        val overrides = mutableSignalOf(mapOf("a" to 2))
        val key = mutableSignalOf("unknown")
        val combined = items + overrides
        val removed = items - key
        assertEquals(overrides.value, (items + overrides.value).value)
        assertTrue((items - "a").value.isEmpty())
        assertEquals(items.value, removed.value)
        assertEquals(overrides.value, combined.value)
        key.value = "a"
        overrides.value = mapOf("b" to 3)
        assertTrue(removed.value.isEmpty())
        assertEquals(mapOf("a" to 1, "b" to 3), combined.value)
    }

    @Test
    fun `map updates preserve existing entries and old snapshots`() {
        val original = mapOf("a" to 1, "b" to null)
        val items = mutableSignalOf(original)
        items.putIfAbsent("b", 7)
        assertNull(items.value["b"])
        items.putIfAbsent("c", 2)
        items.putAll(mapOf("d" to 3))
        items.updateValue("a") { (it ?: 0) + 10 }
        items.updateValue("e") { (it ?: 0) + 4 }
        items.removeAll(setOf("b", "c"))
        items.removeAll { it.key == "d" }
        items.replaceAll { it.value?.times(2) }
        assertEquals(mapOf<String, Int?>("a" to 22, "e" to 8), items.value)
        assertEquals(mapOf("a" to 1, "b" to null), original)
    }

    @Test
    fun `orEmpty switches between missing and present values`() {
        val source = mutableSignalOf<Map<String, Int>?>(null)
        val current = source.orEmpty()
        assertTrue(current.value.isEmpty())
        val data = mapOf("x" to 2)
        source.value = data
        assertEquals(data.toList(), current.value.toList())
        source.value = null
        assertTrue(current.value.isEmpty())
    }

    @Test
    fun `clear publishes an empty value and leaves the original intact`() {
        val original = mapOf("x" to 2)
        val source = mutableSignalOf<Map<String, Int>>(original)
        source.clear()
        assertTrue(source.value.isEmpty())
        assertTrue(original.isNotEmpty())
    }
}
