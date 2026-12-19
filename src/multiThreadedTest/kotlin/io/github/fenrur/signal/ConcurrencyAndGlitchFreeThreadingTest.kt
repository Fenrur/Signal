package io.github.fenrur.signal

import io.github.fenrur.signal.impl.CopyOnWriteArrayList
import io.github.fenrur.signal.operators.*
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.test.*

/**
 * Multi-threaded concurrency and stress tests.
 *
 * Signal graphs are illustrated with ASCII diagrams above each test:
 * - Arrows show data flow direction (top to bottom)
 * - Letters represent signals (a, b, c, etc.)
 * - Operators are shown inline where relevant
 */
class ConcurrencyAndGlitchFreeThreadingTest {

    // =========================================================================
    // CONCURRENT MODIFICATION TESTS
    // Multiple threads modifying signals simultaneously
    // =========================================================================

    @Test
    fun `concurrent - multiple threads incrementing signal`() = repeat(10) {
        //   counter
        //     |
        //   (atomic increments from N threads)
        //
        val counter = mutableSignalOf(0)
        val threads = 10
        val incrementsPerThread = 1000

        runConcurrently(threads) {
            repeat(incrementsPerThread) { counter.update { it + 1 } }
        }

        assertEquals(threads * incrementsPerThread, counter.value)
    }

    @Test
    fun `concurrent - readers and writers`() = repeat(10) {
        //   signal
        //     |
        //   mapped (map * 2)
        //     |
        //   (concurrent reads while writing)
        //
        val signal = mutableSignalOf(0)
        val mapped = signal.map { it * 2 }
        val writers = 5
        val readers = 5
        val operations = 500

        runConcurrently(writers + readers) { worker ->
            if (worker < writers) {
                repeat(operations) { i -> signal.value = i }
            } else {
                repeat(operations) {
                    signal.value
                    assertEquals(0, mapped.value % 2, "Reader $worker observed an odd value")
                }
            }
        }
    }

    @Test
    fun `concurrent - subscribe and unsubscribe while updating`() = repeat(5) {
        //   signal
        //     |
        //   mapped
        //     |
        //   (concurrent subscribe/unsubscribe)
        //
        val signal = mutableSignalOf(0)
        val mapped = signal.map { it * 2 }
        val operations = 200
        runConcurrently(3, timeoutMs = 30_000) { worker ->
            when (worker) {
                0 -> repeat(operations) { i -> signal.value = i }
                1 -> repeat(operations) { mapped.subscribe { }.invoke() }
                2 -> repeat(operations) { signal.subscribe { }.invoke() }
            }
        }
    }

    @Test
    fun `concurrent - complex graph with multiple sources`() = repeat(5) {
        //   a       b       c
        //    \     /|\     /
        //     \   / | \   /
        //      \ /  |  \ /
        //       ab  |   bc
        //        \  |  /
        //         \ | /
        //          abc
        //
        // ab = a + b
        // bc = b + c
        // abc = ab + bc = a + 2b + c
        val a = mutableSignalOf(0)
        val b = mutableSignalOf(0)
        val c = mutableSignalOf(0)

        val ab = combine(a, b) { x, y -> x + y }
        val bc = combine(b, c) { x, y -> x + y }
        val abc = combine(ab, bc) { x, y -> x + y }

        val emissions = CopyOnWriteArrayList<Int>()
        abc.subscribe { it.onSuccess { v -> emissions.add(v) } }

        val updates = 100
        val sources = listOf(a, b, c)
        runConcurrently(sources.size, timeoutMs = 30_000) { worker ->
            repeat(updates) { i -> sources[worker].value = i }
        }

        // Final state should be consistent
        assertEquals(a.value + 2 * b.value + c.value, abc.value)
        assertEquals(abc.value, emissions.last())
    }

    @Test
    fun `concurrent - batch from multiple threads`() = repeat(5) {
        //   a     b
        //    \   /
        //     \ /
        //     sum
        //
        val a = mutableSignalOf(0)
        val b = mutableSignalOf(0)
        val sum = combine(a, b) { x, y -> x + y }

        val emissions = CopyOnWriteArrayList<Int>()
        sum.subscribe { it.onSuccess { v -> emissions.add(v) } }
        emissions.clear()

        val threads = 4
        val batches = 50
        runConcurrently(threads, timeoutMs = 30_000) { t ->
            repeat(batches) { i ->
                batch {
                    a.value = t * 1000 + i
                    b.value = t * 1000 + i
                }
            }
        }

        // Final state should be consistent
        assertEquals(a.value + b.value, sum.value)
        assertEquals(sum.value, emissions.last())
    }

    // =========================================================================
    // OPERATOR THREAD-SAFETY TESTS
    // Verify each operator works correctly under concurrency
    // =========================================================================

    @Test
    fun `concurrent - map operator thread safety`() = repeat(5) {
        //   source
        //     |
        //   mapped (map * 2)
        //
        val source = mutableSignalOf(0)
        val mapped = source.map { it * 2 }
        val events = CopyOnWriteArrayList<Result<Int>>()
        val stop = mapped.subscribe { events.add(it) }
        runConcurrently(4) {
            repeat(100) { i -> source.value = i }
        }

        // Verify actual deliveries before a pull can repair a stale cache.
        assertEquals(198, events.last().getOrThrow())
        source.value = 100
        assertEquals(200, events.last().getOrThrow())
        assertTrue(events.all { it.getOrThrow() % 2 == 0 })
        assertEquals(200, mapped.value)
        stop()
    }

    @Test
    fun `concurrent - filter operator thread safety`() = repeat(5) {
        //   source
        //     |
        //   filtered (filter even)
        //
        val source = mutableSignalOf(0)
        val filtered = source.filter { it % 2 == 0 }

        val emissions = CopyOnWriteArrayList<Int>()
        filtered.subscribe { it.onSuccess { v -> emissions.add(v) } }

        val threads = 4
        val updates = 100
        runConcurrently(threads) {
            repeat(updates) { i -> source.value = i }
        }

        // All emissions should be even
        emissions.forEach { assertEquals(0, it % 2) }
    }

    @Test
    fun `concurrent - combine operator thread safety`() = repeat(5) {
        //   a     b
        //    \   /
        //     \ /
        //   combined
        //
        val a = mutableSignalOf(0)
        val b = mutableSignalOf(0)
        val combined = combine(a, b) { x, y -> x to y }

        val events = CopyOnWriteArrayList<Result<Pair<Int, Int>>>()
        val stop = combined.subscribe { events.add(it) }
        runConcurrently(4) { thread ->
            val source = if (thread < 2) a else b
            repeat(100) { i -> source.value = i }
        }

        assertEquals(99 to 99, events.last().getOrThrow())
        batch { a.value = 100; b.value = 101 }
        assertEquals(100 to 101, events.last().getOrThrow())
        assertTrue(events.all { it.isSuccess })
        assertEquals(100 to 101, combined.value)
        stop()
    }

    @Test
    fun `concurrent - scan operator thread safety`() = repeat(5) {
        //   source
        //     |
        //   scanned (scan + accumulate)
        //
        val source = mutableSignalOf(0)
        val scanned = source.scan(0) { acc, v -> acc + v }

        val emissions = CopyOnWriteArrayList<Int>()
        scanned.subscribe { it.onSuccess { v -> emissions.add(v) } }

        val threads = 4
        val updates = 50
        runConcurrently(threads) {
            repeat(updates) { source.value = 1 }
        }

        // Scan should always produce increasing values
        var prev = Int.MIN_VALUE
        emissions.forEach { v ->
            assertTrue(v >= prev)
            prev = v
        }
    }

    @Test
    fun `concurrent - distinctUntilChangedBy thread safety`() = repeat(5) {
        //   source
        //     |
        //   distinct (by id)
        //
        data class Item(val id: Int, val value: String)

        val source = mutableSignalOf(Item(0, "initial"))
        val distinct = source.distinctUntilChangedBy { it.id }

        val emissions = CopyOnWriteArrayList<Item>()
        distinct.subscribe { it.onSuccess { v -> emissions.add(v) } }

        val threads = 4
        val updates = 50
        runConcurrently(threads) { t ->
            repeat(updates) { i -> source.value = Item(t, "value-$i") }
        }

        assertTrue(emissions.isNotEmpty())
    }

    @Test
    fun `concurrent - bimap operator thread safety`() = repeat(5) {
        //   source <---> bimap
        //      (bidirectional mapping)
        //
        val source = mutableSignalOf(0)
        val bimap = source.bimap(
            forward = { it.toString() },
            reverse = { it.toIntOrNull() ?: 0 }
        )

        val emissions = CopyOnWriteArrayList<String>()
        bimap.subscribe { it.onSuccess { v -> emissions.add(v) } }

        val threads = 4
        val updates = 50
        runConcurrently(threads) { worker ->
            repeat(updates) { i ->
                if (worker < threads / 2) source.value = i
                else bimap.value = i.toString()
            }
        }

        // Value should be consistent
        assertEquals(source.value.toString(), bimap.value)
    }

    // =========================================================================
    // CONSISTENCY TESTS
    // =========================================================================

    @Test
    fun `consistency - derived value always matches source`() = repeat(10) {
        //   source
        //     |
        //   derived (map * 2)
        //
        val source = mutableSignalOf(0)
        val derived = source.map { it * 2 }
        val pair = combine(source, derived) { a, b -> a to b }

        val threads = 4
        val checks = 1000
        val running = AtomicBoolean(true)
        runConcurrently(threads + 1) { worker ->
            if (worker == 0) {
                try {
                    repeat(checks) { i -> source.value = i }
                } finally {
                    running.store(false)
                }
            } else {
                do {
                    val (input, output) = pair.value
                    assertEquals(2 * input, output, "Inconsistent pair for reader $worker")
                } while (running.load())
            }
        }
    }

    // =========================================================================
    // STRESS TESTS
    // High load scenarios
    // =========================================================================

    @Test
    fun `stress - many signals combined`() = repeat(3) {
        //   s0  s1  s2  ...  s9
        //    \   \   \  ...  /
        //     \   \   \ ... /
        //      \   \   \   /
        //       \   \   \ /
        //        \   \   |
        //         \   \ /
        //          \   |
        //           \ /
        //          combined
        //             |
        //            sum
        //
        val signals = (0 until 10).map { mutableSignalOf(0) }
        val combined = signals.combineAll()
        val sum = combined.map { it.sum() }

        val emissions = CopyOnWriteArrayList<Int>()
        sum.subscribe { it.onSuccess { v -> emissions.add(v) } }

        val updates = 100
        runConcurrently(signals.size, timeoutMs = 30_000) { worker ->
            repeat(updates) { i -> signals[worker].value = i }
        }

        // Final sum should be consistent
        val expectedSum = signals.sumOf { it.value }
        assertEquals(expectedSum, sum.value)
    }

    @Test
    fun `stress - rapid subscribe unsubscribe`() = repeat(3) {
        //   source
        //     |
        //   mapped
        //     |
        //   (rapid subscribe/unsubscribe from N threads)
        //
        val source = mutableSignalOf(0)
        val mapped = source.map { it * 2 }

        val threads = 8
        val operations = 500
        runConcurrently(threads, timeoutMs = 30_000) {
            repeat(operations) {
                val unsub = mapped.subscribe { }
                source.update { it + 1 }
                unsub()
            }
        }
    }

    @Test
    fun `stress - deep chain with concurrent updates`() {
        //   source
        //     |
        //    m1 (map + 1)
        //     |
        //    m2 (map + 1)
        //     |
        //    ...
        //     |
        //   m20 (map + 1)
        //
        val source = mutableSignalOf(0)
        var current: Signal<Int> = source

        // Create a chain of 20 mapped signals
        repeat(20) {
            current = current.map { it + 1 }
        }

        val final = current
        val emissions = CopyOnWriteArrayList<Int>()
        final.subscribe { it.onSuccess { v -> emissions.add(v) } }

        val threads = 4
        val updates = 100
        runConcurrently(threads) {
            repeat(updates) { i -> source.value = i }
        }

        // Final value should be source + 20
        assertEquals(source.value + 20, final.value)
    }

    // =========================================================================
    // ADDITIONAL CONCURRENCY TESTS - MAPNOTNULL, FLATMAP, SCAN, BIMAP
    // =========================================================================

    @Test
    fun `concurrent - mapNotNull thread safety`() = repeat(5) {
        // Test that mapNotNull correctly filters nulls under concurrent updates
        val source = mutableSignalOf<Int?>(1)
        val mapped = source.mapNotNull { it?.let { v -> v * 2 } }

        val emissions = CopyOnWriteArrayList<Int>()
        mapped.subscribe { it.onSuccess { v -> emissions.add(v) } }

        val threads = 4
        val updates = 200
        runConcurrently(threads) { threadId ->
            repeat(updates) { i ->
                // Alternate between null and non-null values
                source.value = if (i % 2 == 0) i + threadId * 100 else null
            }
        }

        // All emissions should be non-null and doubled
        assertTrue(emissions.all { it % 2 == 0 })
        // Value should be consistent
        val finalValue = mapped.value
        assertEquals(0, finalValue % 2)
    }

    @Test
    fun `concurrent - flatMap rapid inner signal switching`() = repeat(5) {
        // Test that flatMap correctly handles rapid inner signal switching
        val innerSignals = (0 until 10).map { mutableSignalOf(it * 10) }
        val selector = mutableSignalOf(0)
        val flattened = selector.flatMap { idx -> innerSignals[idx % innerSignals.size] }

        val events = CopyOnWriteArrayList<Result<Int>>()
        val stop = flattened.subscribe { events.add(it) }
        runConcurrently(4) { threadId ->
            repeat(100) { i ->
                selector.value = (threadId * 100 + i) % innerSignals.size
                innerSignals[i % innerSignals.size].value = threadId * 1000 + i
            }
        }

        val active = innerSignals[selector.value]
        assertEquals(active.value, events.last().getOrThrow())
        active.value = -1
        assertEquals(-1, events.last().getOrThrow())
        assertTrue(events.all { it.isSuccess })
        assertEquals(-1, flattened.value)
        stop()
    }

    @Test
    fun `concurrent - scan accumulator consistency`() = repeat(5) {
        val source = mutableSignalOf(0)
        val scanned = source.scan(0) { acc, value -> acc + value }
        val emissions = CopyOnWriteArrayList<Result<Int>>()
        val stop = scanned.subscribe { emissions.add(it) }
        try {
            runConcurrently(4) {
                repeat(100) { source.update { it + 1 } }
            }
            assertEquals(400, source.value)
            val values = emissions.map { it.getOrThrow() }
            assertEquals(0, values.first())
            // Concurrent writes may coalesce, but 400 must contribute.
            assertTrue(values.last() in 400..80_200)
            assertTrue(values.zipWithNext().all { (a, b) -> b > a })
            source.value = 401
            assertEquals(values.last() + 401, emissions.last().getOrThrow())
        } finally {
            stop()
            scanned.close()
        }
    }

    @Test
    fun `concurrent - bimap bidirectional updates`() = repeat(5) {
        val source = mutableSignalOf(10)
        val bimapped = source.bimap(
            forward = { it * 2 },
            reverse = { it / 2 }
        )

        val forwardEmissions = CopyOnWriteArrayList<Int>()
        bimapped.subscribe { it.onSuccess { v -> forwardEmissions.add(v) } }

        val threads = 4
        val updates = 100
        runConcurrently(threads) { threadId ->
            repeat(updates) { i ->
                if (i % 2 == 0) {
                    // Forward update (through source)
                    source.value = threadId * 100 + i
                } else {
                    // Reverse update (through bimapped)
                    bimapped.value = (threadId * 100 + i) * 2
                }
            }
        }

        // Verify consistency: bimapped.value should always be source.value * 2
        assertEquals(source.value * 2, bimapped.value)
    }

    @Test
    fun `concurrent - bindable signal cycle detection`() = repeat(5) {
        // Test that concurrent binding operations correctly detect cycles
        val signals = (0 until 5).map { bindableSignalOf(it) }

        runConcurrently(4) { threadId ->
            repeat(50) { i ->
                val from = (threadId + i) % signals.size
                val to = (from + 1) % signals.size
                try {
                    signals[from].bindTo(signals[to])
                } catch (e: IllegalStateException) {
                    if (e.message?.contains("Circular") != true) throw e
                }
            }
        }

        // Verify no cycles exist in final state
        for (signal in signals) {
            if (signal.isBound()) {
                // Walk the chain and verify no cycles
                val visited = mutableSetOf<Signal<*>>()
                var current: Signal<*>? = signal.currentSignal()
                while (current != null) {
                    if (current in visited) {
                        throw AssertionError("Cycle detected in final state!")
                    }
                    visited.add(current)
                    current = (current as? BindableSignal<*>)?.currentSignal()
                }
            }
        }
    }

    @Test
    fun `concurrent - flatten with closing inner signals`() = repeat(5) {
        // A slot replacement is itself a signal update, so the final routing
        // is well-defined even when a slot is replaced after the last switch.
        val innerSignals = List(10) { mutableSignalOf(mutableSignalOf(it * 10)) }
        val selector = mutableSignalOf(0)
        val flattened = selector.flatMap { innerSignals[it] }.flatten()
        val events = CopyOnWriteArrayList<Result<Int>>()
        val stop = flattened.subscribe { events.add(it) }

        runConcurrently(3) { worker ->
            when (worker) {
                0 -> repeat(100) { i ->
                    selector.value = i % innerSignals.size
                }
                1 -> repeat(100) { i ->
                    innerSignals[i % innerSignals.size].value.value = i * 100
                }
                2 -> repeat(20) { i ->
                    val slot = innerSignals[i % innerSignals.size]
                    slot.value.close()
                    slot.value = mutableSignalOf((i + 1) * 1000)
                }
            }
        }

        val current = innerSignals[selector.value].value
        assertEquals(current.value, events.last().getOrThrow())
        current.value = -1
        assertEquals(-1, events.last().getOrThrow())
        assertTrue(events.all { it.isSuccess })
        assertEquals(-1, flattened.value)
        stop()
    }
}
