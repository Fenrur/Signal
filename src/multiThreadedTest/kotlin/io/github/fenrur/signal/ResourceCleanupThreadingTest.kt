package io.github.fenrur.signal

import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.operators.*
import kotlin.test.*

/**
 * Threading tests for resource cleanup, subscription management.
 * Verifies thread-safety of subscribe/unsubscribe and close operations.
 */
class ResourceCleanupThreadingTest {

    // =========================================================================
    // CONCURRENT SUBSCRIBE/UNSUBSCRIBE
    // =========================================================================

    @Test
    fun `concurrent subscribe and unsubscribe is thread-safe`() = repeat(10) {
        val source = DefaultMutableSignal(0)
        val mapped = source.map { it * 2 }
        runConcurrently(16, timeoutMs = 5_000) { worker ->
            if (worker == 15) {
                repeat(100) { i -> source.value = i }
            } else {
                val subscriptions = if (worker < 10) 50 else 100
                repeat(subscriptions) { mapped.subscribe { }.invoke() }
            }
        }

        // Signal still works
        source.value = 999
        assertEquals(1998, mapped.value)
    }

    @Test
    fun `concurrent close is thread-safe`() = repeat(10) {
        val source = DefaultMutableSignal(0)
        val signals = (1..10).map { source.map { v -> v * it } }
        signals.forEach { signal -> signal.subscribe { } }

        runConcurrently(signals.size + 1, timeoutMs = 5_000) { worker ->
            if (worker < signals.size) signals[worker].close()
            else repeat(100) { i -> source.value = i }
        }

        // All signals are closed
        signals.forEach { assertTrue(it.isClosed) }
    }
}
