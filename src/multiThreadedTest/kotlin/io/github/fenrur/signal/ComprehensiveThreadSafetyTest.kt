package io.github.fenrur.signal

import io.github.fenrur.signal.impl.CopyOnWriteArrayList
import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.operators.*
import kotlin.test.*

/**
 * Comprehensive thread-safety tests for all operators.
 * Tests cover concurrent read/write, subscription management, and error handling.
 */
class ComprehensiveThreadSafetyTest {

    // =========================================================================
    // PAIRWISE OPERATOR THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - pairwise operator thread safety`() = repeat(5) {
        val source = DefaultMutableSignal(0)
        val pairwise = source.pairwise()
        val emissions = CopyOnWriteArrayList<Result<Pair<Int, Int>>>()
        val cancel = pairwise.subscribe { emissions.add(it) }
        try {
            assertEquals(0 to 0, emissions.single().getOrThrow())
            emissions.clear()
            runConcurrently(4) {
                repeat(50) { source.update { it + 1 } }
            }

            // Overlapping writes may coalesce. Inspect actual deliveries before
            // any pull can repair a missed notification.
            assertEquals(200, source.value)
            val pairs = emissions.map { it.getOrThrow() }
            assertTrue(pairs.isNotEmpty())
            assertEquals(200, pairs.last().second)
            assertTrue(pairs.all { (before, after) -> before in 0 until after && after <= 200 })
            assertTrue(pairs.zipWithNext().all { (a, b) -> a.second < b.second })

            source.value = 201
            assertEquals(200 to 201, emissions.last().getOrThrow())
            source.value = 202
            assertEquals(201 to 202, emissions.last().getOrThrow())
        } finally {
            cancel()
            pairwise.close()
        }
    }

    // =========================================================================
    // WITHLATESTFROM OPERATOR THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - withLatestFrom operator thread safety`() = repeat(5) {
        val source = DefaultMutableSignal(0)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }
        val emissions = CopyOnWriteArrayList<Result<Int>>()
        val cancel = combined.subscribe { emissions.add(it) }
        try {
            emissions.clear()
            runConcurrently(4) { worker ->
                repeat(100) {
                    if (worker < 2) source.update { it + 1 }
                    else other.update { it + 1_000 }
                }
            }

            // The thousands encode the secondary, the remainder the primary.
            assertEquals(200, source.value)
            assertEquals(200_100, other.value)
            val sums = emissions.map { it.getOrThrow() }
            assertTrue(sums.isNotEmpty())
            assertTrue(sums.all { it / 1_000 in 0..200 && it % 1_000 in 101..300 })
            assertEquals(300, sums.last() % 1_000)
            val count = emissions.size
            other.value = 500
            assertEquals(count, emissions.size)
            source.value = 50
            assertEquals(550, emissions.last().getOrThrow())
        } finally {
            cancel()
            combined.close()
        }
    }

    // =========================================================================
    // ZIP OPERATOR THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - zip operator thread safety`() = repeat(5) {
        val a = DefaultMutableSignal(0)
        val b = DefaultMutableSignal("init")
        val zipped = zip(a, b)
        val emissions = CopyOnWriteArrayList<Pair<Int, String>>()

        zipped.subscribe { result ->
            result.onSuccess { emissions.add(it) }
        }
        emissions.clear()

        runConcurrently(4) { worker ->
            val threadId = worker % 2
            repeat(50) { i ->
                if (worker < 2) a.value = threadId * 100 + i
                else b.value = "thread$threadId-value$i"
            }
        }

        // All emissions should be valid pairs
        assertTrue(emissions.isNotEmpty())
        emissions.forEach { pair ->
            assertNotNull(pair.first)
            assertNotNull(pair.second)
        }

        // Signal should still be functional
        a.value = 999
        b.value = "final"
        assertEquals(999 to "final", zipped.value)
    }

    // =========================================================================
    // COMBINEALL OPERATOR THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - combineAll operator thread safety`() = repeat(5) {
        val signals = List(5) { DefaultMutableSignal(it) }
        val combined = signals.combineAll()
        val emissions = CopyOnWriteArrayList<List<Int>>()

        combined.subscribe { result ->
            result.onSuccess { emissions.add(it) }
        }
        emissions.clear()

        runConcurrently(signals.size) { idx ->
            repeat(50) { i -> signals[idx].value = idx * 100 + i }
        }

        // All emissions should have 5 elements
        assertTrue(emissions.isNotEmpty())
        emissions.forEach { list ->
            assertEquals(5, list.size)
        }

        // Signal should still be functional
        signals[0].value = 1000
        assertEquals(1000, combined.value[0])
    }

    // =========================================================================
    // BOOLEAN OPERATORS THREAD-SAFETY
    // =========================================================================

    private fun writeBooleansConcurrently(a: MutableSignal<Boolean>, b: MutableSignal<Boolean>) {
        runConcurrently(4) { worker ->
            if (worker < 2) repeat(100) { a.value = it % 2 == 0 }
            else repeat(100) { b.value = it % 3 == 0 }
        }
    }

    @Test
    fun `concurrent - and operator thread safety`() = repeat(5) {
        val a = DefaultMutableSignal(true)
        val b = DefaultMutableSignal(true)
        val result = a.and(b)
        val emissions = CopyOnWriteArrayList<Boolean>()

        result.subscribe { r -> r.onSuccess { emissions.add(it) } }
        emissions.clear()

        writeBooleansConcurrently(a, b)

        // All emissions should be valid booleans
        assertTrue(emissions.isNotEmpty())

        // Final state should be consistent
        a.value = true
        b.value = true
        assertTrue(result.value)

        a.value = false
        assertFalse(result.value)
    }

    @Test
    fun `concurrent - or operator thread safety`() = repeat(5) {
        val a = DefaultMutableSignal(false)
        val b = DefaultMutableSignal(false)
        val result = a.or(b)
        val emissions = CopyOnWriteArrayList<Boolean>()

        result.subscribe { r -> r.onSuccess { emissions.add(it) } }
        emissions.clear()

        writeBooleansConcurrently(a, b)

        // Final state should be consistent
        a.value = false
        b.value = false
        assertFalse(result.value)

        a.value = true
        assertTrue(result.value)
    }

    @Test
    fun `concurrent - xor operator thread safety`() = repeat(5) {
        val a = DefaultMutableSignal(false)
        val b = DefaultMutableSignal(false)
        val result = a.xor(b)

        writeBooleansConcurrently(a, b)

        // Final state should be consistent
        a.value = true
        b.value = false
        assertTrue(result.value)

        b.value = true
        assertFalse(result.value)
    }

    @Test
    fun `concurrent - not operator thread safety`() = repeat(5) {
        val source = DefaultMutableSignal(true)
        val negated = source.not()
        val emissions = CopyOnWriteArrayList<Boolean>()

        negated.subscribe { r -> r.onSuccess { emissions.add(it) } }
        emissions.clear()

        runConcurrently(4) {
            repeat(100) { i -> source.value = i % 2 == 0 }
        }

        // Final state should be consistent
        source.value = true
        assertFalse(negated.value)

        source.value = false
        assertTrue(negated.value)
    }

    // =========================================================================
    // NUMERIC OPERATORS THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - plus operator thread safety`() = repeat(5) {
        val a = DefaultMutableSignal(0)
        val b = DefaultMutableSignal(0)
        val sum = a + b
        val emissions = CopyOnWriteArrayList<Int>()

        sum.subscribe { r -> r.onSuccess { emissions.add(it) } }
        emissions.clear()

        runConcurrently(4) { worker ->
            val source = if (worker < 2) a else b
            val threadId = worker % 2
            repeat(100) { i -> source.value = threadId * 100 + i }
        }

        // Final state should be consistent
        a.value = 10
        b.value = 20
        assertEquals(30, sum.value)
    }

    @Test
    fun `concurrent - minus operator thread safety`() = repeat(5) {
        val a = DefaultMutableSignal(100)
        val b = DefaultMutableSignal(0)
        val diff = a - b

        runConcurrently(4) { worker ->
            val source = if (worker < 2) a else b
            repeat(100) { i -> source.value = i }
        }

        a.value = 50
        b.value = 30
        assertEquals(20, diff.value)
    }

    @Test
    fun `concurrent - times operator thread safety`() = repeat(5) {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal(1)
        val product = a * b

        runConcurrently(4) { worker ->
            val source = if (worker < 2) a else b
            repeat(100) { i -> source.value = i + 1 }
        }

        a.value = 7
        b.value = 8
        assertEquals(56, product.value)
    }

    @Test
    fun `concurrent - div operator thread safety`() = repeat(5) {
        val a = DefaultMutableSignal(100)
        val b = DefaultMutableSignal(1)
        val quotient = a / b

        runConcurrently(4) { worker ->
            repeat(100) { i ->
                if (worker < 2) a.value = (i + 1) * 10
                else b.value = i + 1 // Avoid division by zero
            }
        }

        a.value = 100
        b.value = 5
        assertEquals(20, quotient.value)
    }

    @Test
    fun `concurrent - rem operator thread safety`() = repeat(5) {
        val a = DefaultMutableSignal(100)
        val b = DefaultMutableSignal(1)
        val remainder = a % b

        runConcurrently(4) { worker ->
            val source = if (worker < 2) a else b
            repeat(100) { i -> source.value = i + 1 }
        }

        a.value = 17
        b.value = 5
        assertEquals(2, remainder.value)
    }

    // =========================================================================
    // FILTERNOTNULL OPERATOR THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - filterNotNull operator thread safety`() = repeat(5) {
        val source = DefaultMutableSignal<Int?>(0)
        val filtered: Signal<*> = source.filterNotNull()
        val emissions = CopyOnWriteArrayList<Any?>()

        filtered.subscribe { r -> r.onSuccess { emissions.add(it) } }
        emissions.clear()

        runConcurrently(4) { threadId ->
            repeat(100) { i ->
                source.value = if (i % 3 == 0) null else threadId * 100 + i
            }
        }

        // All emissions should be non-null
        assertTrue(emissions.all { it != null })

        // Signal should still be functional
        source.value = 42
        assertEquals(42, filtered.value)
    }

    // =========================================================================
    // FILTERISINSTANCE OPERATOR THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - filterIsInstance operator thread safety`() = repeat(5) {
        val source = DefaultMutableSignal<Any>("init")
        val filtered: Signal<*> = source.filterIsInstance<String>()
        val emissions = CopyOnWriteArrayList<Any?>()

        filtered.subscribe { r -> r.onSuccess { emissions.add(it) } }
        emissions.clear()

        runConcurrently(4) { threadId ->
            repeat(100) { i ->
                source.value = if (i % 2 == 0) "str-$threadId-$i" else i
            }
        }

        // All emissions should be strings
        assertTrue(emissions.all { it is String })

        // Signal should still be functional
        source.value = "final"
        assertEquals("final", filtered.value)
    }

    // =========================================================================
    // FLATTEN (DIRECT) OPERATOR THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - flatten operator thread safety`() = repeat(5) {
        val inner1 = DefaultMutableSignal(1)
        val inner2 = DefaultMutableSignal(100)
        val outer = DefaultMutableSignal<Signal<Int>>(inner1)
        val flattened = outer.flatten()
        val events = CopyOnWriteArrayList<Result<Int>>()
        val stop = flattened.subscribe { events.add(it) }

        runConcurrently(4) { worker ->
            repeat(50) { i ->
                if (worker < 2) {
                    inner1.value = worker * 100 + i
                    inner2.value = worker * 1000 + i
                } else {
                    outer.value = if (i % 2 == 0) inner1 else inner2
                }
            }
        }

        assertEquals(outer.value.value, events.last().getOrThrow())
        outer.value = inner1
        inner1.value = 999
        assertEquals(999, events.last().getOrThrow())
        assertTrue(events.all { it.isSuccess })
        assertEquals(999, flattened.value)
        stop()
    }

    // =========================================================================
    // RUNNINGREDUCE OPERATOR THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - runningReduce operator thread safety`() = repeat(5) {
        val source = DefaultMutableSignal(1)
        val reduced = source.runningReduce { acc, v -> acc + v }
        val emissions = CopyOnWriteArrayList<Int>()

        reduced.subscribe { r -> r.onSuccess { emissions.add(it) } }
        emissions.clear()

        runConcurrently(4) {
            repeat(25) { i -> source.value = i + 1 }
        }

        // Signal should still be functional
        val currentValue = reduced.value
        source.value = 10
        assertEquals(currentValue + 10, reduced.value)
    }

    // =========================================================================
    // ORDEFAULT OPERATOR THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - orDefault operator thread safety`() = repeat(5) {
        val source = DefaultMutableSignal<Int?>(1)
        val withDefault = source.orDefault(0)
        val emissions = CopyOnWriteArrayList<Int>()

        withDefault.subscribe { r -> r.onSuccess { emissions.add(it) } }
        emissions.clear()

        runConcurrently(4) { threadId ->
            repeat(50) { i ->
                source.value = if (i % 3 == 0) null else threadId * 100 + i
            }
        }

        // No emissions should contain null (0 when null)
        emissions.forEach { v ->
            assertNotNull(v)
        }

        // Signal should still be functional
        source.value = null
        assertEquals(0, withDefault.value)

        source.value = 42
        assertEquals(42, withDefault.value)
    }

    // =========================================================================
    // ORELSE OPERATOR THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - orElse operator thread safety`() = repeat(5) {
        val primary = DefaultMutableSignal<Int?>(1)
        val fallback = DefaultMutableSignal(999)
        val result = primary.orElse(fallback)
        val emissions = CopyOnWriteArrayList<Int>()

        result.subscribe { r -> r.onSuccess { emissions.add(it) } }
        emissions.clear()

        runConcurrently(4) { worker ->
            val threadId = worker % 2
            repeat(50) { i ->
                if (worker < 2) primary.value = if (i % 3 == 0) null else threadId * 100 + i
                else fallback.value = threadId * 1000 + i
            }
        }

        // Signal should still be functional
        primary.value = null
        fallback.value = 100
        assertEquals(100, result.value)

        primary.value = 50
        assertEquals(50, result.value)
    }

    // =========================================================================
    // MUTABLE SIGNAL OPERATORS THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - toggle operator thread safety`() = repeat(5) {
        val signal = DefaultMutableSignal(false)
        runConcurrently(4) { repeat(100) { signal.toggle() } }
        assertFalse(signal.value)
        signal.toggle()
        assertTrue(signal.value)
    }

    @Test
    fun `concurrent - increment operator thread safety`() = repeat(5) {
        val signal = DefaultMutableSignal(0)

        runConcurrently(4) { repeat(100) { signal.increment() } }

        // All increments should be reflected (atomic update)
        assertEquals(400, signal.value)
    }

    @Test
    fun `concurrent - decrement operator thread safety`() = repeat(5) {
        val signal = DefaultMutableSignal(1000)

        runConcurrently(4) { repeat(100) { signal.decrement() } }

        // All decrements should be reflected
        assertEquals(600, signal.value)
    }

    @Test
    fun `concurrent - list add operator thread safety`() = repeat(5) {
        val signal = DefaultMutableSignal(emptyList<Int>())

        runConcurrently(4) { threadId ->
            repeat(50) { i -> signal.add(threadId * 100 + i) }
        }

        // All elements should be added
        assertEquals(200, signal.value.size)
    }

    // =========================================================================
    // STRING OPERATORS THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - string plus operator thread safety`() = repeat(5) {
        val a = DefaultMutableSignal("Hello")
        val b = DefaultMutableSignal("World")
        val concat = a + b

        runConcurrently(4) { worker ->
            val source = if (worker < 2) a else b
            val prefix = if (worker < 2) "A" else "B"
            val threadId = worker % 2
            repeat(50) { i -> source.value = "$prefix$threadId-$i" }
        }

        // Final state should be consistent
        a.value = "Hello"
        b.value = "World"
        assertEquals("HelloWorld", concat.value)
    }

    @Test
    fun `concurrent - string length operator thread safety`() = repeat(5) {
        val source = DefaultMutableSignal("init")
        val length = source.length()
        val emissions = CopyOnWriteArrayList<Int>()

        length.subscribe { r -> r.onSuccess { emissions.add(it) } }
        emissions.clear()

        runConcurrently(4) { threadId ->
            repeat(50) { i -> source.value = "thread$threadId-value$i" }
        }

        // All lengths should be positive
        assertTrue(emissions.all { it >= 0 })

        // Final state
        source.value = "test"
        assertEquals(4, length.value)
    }

    // =========================================================================
    // COLLECTION OPERATORS THREAD-SAFETY
    // =========================================================================

    @Test
    fun `concurrent - list size operator thread safety`() = repeat(5) {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val size = source.size()

        runConcurrently(4) { threadId ->
            repeat(50) { i -> source.value = List(i + 1) { threadId * 100 + it } }
        }

        // Final state
        source.value = listOf(1, 2, 3, 4, 5)
        assertEquals(5, size.value)
    }

    @Test
    fun `concurrent - mapList operator thread safety`() = repeat(5) {
        val source = DefaultMutableSignal(listOf(1, 2, 3))
        val doubled = source.mapList { it * 2 }
        val emissions = CopyOnWriteArrayList<List<Int>>()

        doubled.subscribe { r -> r.onSuccess { emissions.add(it) } }
        emissions.clear()

        runConcurrently(4) { threadId ->
            repeat(50) { i -> source.value = listOf(threadId, i, threadId + i) }
        }

        // All emissions should be correctly doubled
        emissions.forEach { list ->
            assertTrue(list.all { it % 2 == 0 || it == 0 })
        }

        // Final state
        source.value = listOf(1, 2, 3)
        assertEquals(listOf(2, 4, 6), doubled.value.toList())
    }
}
