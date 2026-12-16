package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class SignalExtensionsTest {

    @Test
    fun `map transforms signal value`() {
        val source = DefaultMutableSignal(10)
        val mapped = source.map { it * 2 }

        assertEquals(20, mapped.value)
    }

    @Test
    fun `map updates when source changes`() {
        val source = DefaultMutableSignal(10)
        val mapped = source.map { it * 2 }

        source.value = 20

        assertEquals(40, mapped.value)
    }

    @Test
    fun `map can change type`() {
        val source = DefaultMutableSignal(42)
        val mapped = source.map { "Value: $it" }

        assertEquals("Value: 42", mapped.value)
    }

    @Test
    fun `mapToString converts to string`() {
        val source = DefaultMutableSignal(42)
        val mapped = source.mapToString()

        assertEquals("42", mapped.value)
    }

    @Test
    fun `mapToString works with complex objects`() {
        data class Person(val name: String)
        val source = DefaultMutableSignal(Person("John"))
        val mapped = source.mapToString()

        assertEquals("Person(name=John)", mapped.value)
    }

    @Test
    fun `mapNotNull filters out null values`() {
        val source = DefaultMutableSignal(10)
        val mapped = source.mapNotNull { if (it > 5) it * 2 else null }

        assertEquals(20, mapped.value)
    }

    @Test
    fun `mapNotNull retains last non-null value when transform returns null`() {
        val source = DefaultMutableSignal(10)
        val mapped = source.mapNotNull { if (it > 5) it * 2 else null }

        source.value = 3 // Transform returns null
        assertEquals(20, mapped.value) // Retains previous value

        source.value = 15 // Transform returns non-null
        assertEquals(30, mapped.value)
    }

    @Test
    fun `mapNotNull throws if initial value transforms to null`() {
        val source = DefaultMutableSignal(3)

        assertFailsWith<IllegalStateException> {
            source.mapNotNull { if (it > 5) it * 2 else null }
        }
    }

    @Test
    fun `mapNotNull notifies only for non-null values`() {
        val source = DefaultMutableSignal(10)
        val mapped = source.mapNotNull { if (it > 5) it * 2 else null }
        val values = mutableListOf<Int>()

        mapped.subscribe { it.onSuccess { v -> values.add(v) } }
        values.clear()

        source.value = 20 // non-null
        source.value = 3  // null - should not notify
        source.value = 15 // non-null

        assertEquals(listOf(40, 30), values)
    }

    @Test
    fun `scan accumulates values`() {
        val source = DefaultMutableSignal(1)
        // scan applies accumulator(initial, source.value) once at construction
        // With lazy subscription, accumulator only runs again when subscribed AND source changes
        val accumulated = source.scan(0) { acc, value -> acc + value }

        // Initial: accumulator(0, 1) = 1
        assertEquals(1, accumulated.value)

        // Subscribe to enable reactive updates
        accumulated.subscribe { }

        source.value = 2
        assertEquals(3, accumulated.value) // 1 + 2

        source.value = 3
        assertEquals(6, accumulated.value) // 3 + 3
    }

    @Test
    fun `scan can change type`() {
        val source = DefaultMutableSignal(1)
        val accumulated = source.scan("") { acc, value -> "$acc$value" }

        // Initial: "" + "1" = "1"
        assertEquals("1", accumulated.value)

        // Subscribe to enable reactive updates
        accumulated.subscribe { }

        source.value = 2
        assertEquals("12", accumulated.value)
    }

    @Test
    fun `runningReduce accumulates from initial value`() {
        val source = DefaultMutableSignal(10)
        var calls = 0
        val reduced = source.runningReduce { acc, value ->
            calls++
            acc + value
        }
        val values = mutableListOf<Int>()
        reduced.subscribe { values.add(it.getOrThrow()) }
        assertEquals(0, calls)
        assertEquals(10, reduced.value)

        source.value = 5
        assertEquals(1, calls)
        assertEquals(listOf(10, 15), values)
        assertEquals(15, reduced.value)
    }

    @Test
    fun `pairwise emits pairs of consecutive values`() {
        val source = DefaultMutableSignal(1)
        val pairs = source.pairwise()

        // Initial pair is (initial, initial)
        assertEquals(1 to 1, pairs.value)

        // Subscribe to enable reactive tracking of previous values
        pairs.subscribe { }

        source.value = 2
        assertEquals(1 to 2, pairs.value)

        source.value = 3
        assertEquals(2 to 3, pairs.value)
    }

    @Test
    fun `flatten flattens nested signals`() {
        val inner1 = DefaultMutableSignal(10)
        val inner2 = DefaultMutableSignal(20)
        val outer =
            DefaultMutableSignal(inner1 as Signal<Int>)
        val flattened = outer.flatten()

        assertEquals(10, flattened.value)

        outer.value = inner2
        assertEquals(20, flattened.value)
    }

    @Test
    fun `flatten updates when inner signal changes`() {
        val inner = DefaultMutableSignal(10)
        val outer =
            DefaultMutableSignal(inner as Signal<Int>)
        val flattened = outer.flatten()

        inner.value = 30
        assertEquals(30, flattened.value)
    }

    @Test
    fun `flatMap maps and flattens`() {
        val source = DefaultMutableSignal(1)
        val flattened = source.flatMap { DefaultMutableSignal(it * 10) }

        assertEquals(10, flattened.value)

        source.value = 2
        assertEquals(20, flattened.value)
    }

    @Test
    fun `switchMap is alias for flatMap`() {
        val source = DefaultMutableSignal(1)
        val switched = source.switchMap { DefaultMutableSignal(it * 10) }

        assertEquals(10, switched.value)
    }

    @Test
    fun `filter keeps matching values`() {
        val source = DefaultMutableSignal(10)
        val filtered = source.filter { it > 5 }

        assertEquals(10, filtered.value)
    }

    @Test
    fun `filter retains last matching value`() {
        val source = DefaultMutableSignal(10)
        val filtered = source.filter { it > 5 }

        source.value = 3 // doesn't match
        assertEquals(10, filtered.value) // retains previous

        source.value = 15
        assertEquals(15, filtered.value)
    }

    @Test
    fun `filterIsInstance refuses an invalid initial value`() {
        assertFailsWith<IllegalStateException> {
            mutableSignalOf<Any>(42).filterIsInstance<String>()
        }
    }

    @Test
    fun `filterIsInstance keeps null when the requested type is nullable`() {
        val source = mutableSignalOf<Any?>(null)
        val filtered = source.filterIsInstance<String?>()
        val values = mutableListOf<String?>()
        filtered.subscribe { values.add(it.getOrThrow()) }

        source.value = 42
        source.value = "ok"
        source.value = null
        source.value = false
        assertEquals(listOf(null, "ok", null), values)
        assertNull(filtered.value)
    }

    @Test
    fun `filterIsInstance filters by type`() {
        val source = DefaultMutableSignal<Any>("hello")
        val filtered = source.filterIsInstance<String>()

        assertEquals("hello", filtered.value)

        source.value = 42
        assertEquals("hello", filtered.value) // retains previous

        source.value = "world"
        assertEquals("world", filtered.value)
    }

    @Test
    fun `distinctUntilChangedBy only emits when key changes`() {
        data class Person(val id: Int, val name: String)
        val source = DefaultMutableSignal(Person(1, "John"))
        val distinct = source.distinctUntilChangedBy { it.id }
        val values = mutableListOf<Person>()

        distinct.subscribe { it.onSuccess { v -> values.add(v) } }
        values.clear()

        source.value = Person(1, "Jane") // same id, different name
        source.value = Person(2, "Bob")  // different id

        assertEquals(listOf(Person(2, "Bob")), values)
    }

    @Test
    fun `distinctUntilChanged is a no-op`() {
        val source = DefaultMutableSignal(10)
        val distinct = source.distinctUntilChanged()

        assertSame(source, distinct)
    }

    @Test
    fun `eq compares signals for equality`() {
        val a = DefaultMutableSignal(10)
        val b = DefaultMutableSignal(10)
        val result = a eq b

        assertTrue(result.value)

        b.value = 20
        assertFalse(result.value)
    }

    @Test
    fun `eq works with strings`() {
        val a = DefaultMutableSignal("hello")
        val b = DefaultMutableSignal("hello")
        val result = a eq b

        assertTrue(result.value)
    }

    @Test
    fun `neq compares signals for inequality`() {
        val a = DefaultMutableSignal(10)
        val b = DefaultMutableSignal(20)
        val result = a neq b

        assertTrue(result.value)

        b.value = 10
        assertFalse(result.value)
    }

    @Test
    fun `onEach executes side effect`() {
        val source = DefaultMutableSignal(10)
        val sideEffects = mutableListOf<Int>()
        val result = source.onEach { sideEffects.add(it) }

        assertEquals(10, result.value)
        assertTrue(sideEffects.contains(10))

        source.value = 20
        result.value // trigger
        assertTrue(sideEffects.contains(20))
    }

    @Test
    fun `tap is alias for onEach`() {
        val source = DefaultMutableSignal(10)
        val tapped = mutableListOf<Int>()
        val result = source.tap { tapped.add(it) }

        assertEquals(10, result.value)
        assertTrue(tapped.contains(10))
    }

    @Test
    fun `operators can be chained`() {
        val source = DefaultMutableSignal(10)
        val result = source
            .map { it * 2 }
            .map { it + 5 }
            .mapToString()

        assertEquals("25", result.value)

        source.value = 20
        assertEquals("45", result.value)
    }

    @Test
    fun `combine and map can be chained`() {
        val a = DefaultMutableSignal(10)
        val b = DefaultMutableSignal(20)
        val result = combine(a, b) { x, y -> x + y }
            .map { it * 2 }
            .mapToString()

        assertEquals("60", result.value)
    }

    @Test
    fun `changes propagate through chain`() {
        val source = DefaultMutableSignal(10)
        val doubled = source.map { it * 2 }
        val values = mutableListOf<Int>()

        doubled.subscribe { it.onSuccess { v -> values.add(v) } }

        source.value = 20
        source.value = 30

        assertEquals(listOf(20, 40, 60), values)
    }

    @Test
    fun `constant comparisons follow changes including null`() {
        val x = mutableSignalOf<String?>("before")
        val missing = x eq null
        val changed = x neq "before"
        assertFalse(missing.value)
        assertFalse(changed.value)
        x.value = null
        assertTrue(missing.value)
        assertTrue(changed.value)
    }

    @Test
    fun `logging preserves values and can be chained`() {
        val x = mutableSignalOf(4)
        val output = x.log("test").map { it * 2 }
        assertEquals(4, x.log().value)
        assertEquals(8, output.value)
        x.value = 6
        assertEquals(12, output.value)
    }
}
