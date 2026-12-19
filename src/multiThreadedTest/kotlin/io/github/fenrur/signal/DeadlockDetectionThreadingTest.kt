package io.github.fenrur.signal

import io.github.fenrur.signal.impl.CopyOnWriteArrayList
import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.impl.batch
import io.github.fenrur.signal.operators.combine
import io.github.fenrur.signal.operators.flatten
import io.github.fenrur.signal.operators.map
import kotlin.concurrent.atomics.*
import kotlin.test.*

/**
 * Threading tests for deadlock detection and prevention.
 * Verifies that no deadlock conditions can occur under concurrent operations.
 */
@OptIn(ExperimentalAtomicApi::class)
class DeadlockDetectionThreadingTest {

    // =========================================================================
    // NO DEADLOCK UNDER CONCURRENT OPERATIONS
    // =========================================================================

    @Test
    fun `no deadlock with concurrent subscribe and update`() = repeat(5) {
        val source = DefaultMutableSignal(0)
        val mapped = source.map { it * 2 }

        runConcurrently(4) { worker ->
            if (worker < 2) repeat(100) { mapped.subscribe { }.invoke() }
            else repeat(100) { i -> source.value = i }
        }
    }

    @Test
    fun `no deadlock with concurrent batch operations`() = repeat(5) {
        val source = DefaultMutableSignal(0)
        source.map { it * 2 }

        runConcurrently(4) {
            repeat(50) { i ->
                batch {
                    source.value = i
                    source.value = i + 1
                }
            }
        }
    }

    @Test
    fun `no deadlock with nested signal access during update`() = repeat(5) {
        val inner = DefaultMutableSignal(0)
        val outer = DefaultMutableSignal<Signal<Int>>(inner)
        val flattened = outer.flatten()

        runConcurrently(4) { worker ->
            if (worker < 2) repeat(50) { i -> inner.value = worker * 100 + i }
            else repeat(50) { flattened.value }
        }
    }

    @Test
    fun `no deadlock with listener modifying source`() = repeat(5) {
        val source = DefaultMutableSignal(0)
        val updates = AtomicInt(0)

        // Listener that modifies the source (recursive update)
        source.subscribe { r ->
            r.onSuccess { v ->
                if (v < 5) {
                    // This triggers a recursive update
                    source.update { it + 1 }
                }
                updates.incrementAndFetch()
            }
        }

        runConcurrently(4, timeoutMs = 30_000) {
            repeat(10) {
                source.value = 0
                testSleep(10)
            }
        }
    }

    // =========================================================================
    // COMPLEX CONCURRENT SCENARIOS
    // =========================================================================

    @Test
    fun `no deadlock with combined signal diamond and concurrent updates`() = repeat(5) {
        val a = DefaultMutableSignal(1)
        val b = a.map { it * 2 }
        val c = a.map { it * 3 }
        val d = combine(b, c) { x, y -> x + y }

        val emissions = CopyOnWriteArrayList<Int>()
        d.subscribe { r -> r.onSuccess { emissions.add(it) } }

        runConcurrently(4) {
            repeat(50) { i -> a.value = i }
        }

        // Verify consistency
        a.value = 10
        assertEquals(50, d.value)  // 10*2 + 10*3
    }

    @Test
    fun `no deadlock with rebinding during updates`() = repeat(5) {
        val source1 = DefaultMutableSignal(1)
        val source2 = DefaultMutableSignal(100)
        val bindable = bindableSignalOf(source1)

        val emissions = CopyOnWriteArrayList<Int>()
        bindable.subscribe { r -> r.onSuccess { emissions.add(it) } }

        runConcurrently(4) { worker ->
            when (worker) {
                0 -> repeat(50) { i -> source1.value = i }
                1 -> repeat(50) { i -> source2.value = i + 100 }
                2 -> repeat(25) {
                    bindable.bindTo(source1)
                    testSleep(1)
                    bindable.bindTo(source2)
                    testSleep(1)
                }
                3 -> repeat(100) { bindable.value }
            }
        }
    }

    // =========================================================================
    // CONCURRENT BINDING SCENARIOS
    // =========================================================================

    @Test
    fun `concurrent rebinding is safe`() = repeat(5) {
        val source1 = DefaultMutableSignal(1)
        val source2 = DefaultMutableSignal(2)
        val source3 = DefaultMutableSignal(3)
        val bindable = bindableSignalOf(source1)

        val sources = listOf(source1, source2, source3)
        runConcurrently(sources.size) { worker ->
            repeat(50) { bindable.bindTo(sources[worker]) }
        }

        // Bindable should be bound to one of the sources
        val value = bindable.value
        assertTrue(value == 1 || value == 2 || value == 3)
    }

    @Test
    fun `concurrent read during rebind is safe`() = repeat(5) {
        val source1 = DefaultMutableSignal(1)
        val source2 = DefaultMutableSignal(2)
        val bindable = bindableSignalOf(source1)

        val values = CopyOnWriteArrayList<Int>()

        runConcurrently(4) { worker ->
            if (worker < 2) {
                val source = if (worker == 0) source1 else source2
                repeat(100) { bindable.bindTo(source) }
            } else {
                repeat(100) { values.add(bindable.value) }
            }
        }

        // All values should be either 1 or 2
        assertTrue(values.all { it == 1 || it == 2 })
    }
}
