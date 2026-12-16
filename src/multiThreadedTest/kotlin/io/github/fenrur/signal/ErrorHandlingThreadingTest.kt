package io.github.fenrur.signal

import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.operators.map
import kotlin.concurrent.atomics.*
import kotlin.test.*

/**
 * Threading tests for error handling and propagation through the signal graph.
 */
@OptIn(ExperimentalAtomicApi::class)
class ErrorHandlingThreadingTest {

    @Test
    fun `concurrent errors do not corrupt signal state`() {
        val source = DefaultMutableSignal(0)
        val failure = IllegalArgumentException("Negative input")
        val mapped = source.map { value ->
            if (value < 0) throw failure
            value * 2
        }

        // Readers may see either of the writer's inputs, but both inputs in a
        // phase have the same success/failure contract regardless of scheduling.
        for (sign in listOf(1, -1, 1)) {
            source.value = sign
            runConcurrently(6) { worker ->
                if (worker == 0) {
                    repeat(50) { source.value = sign * (2 - it % 2) }
                } else {
                    repeat(100) {
                        if (sign < 0) {
                            val error = assertFailsWith<IllegalArgumentException> { mapped.value }
                            assertSame(failure, error)
                        } else {
                            val result = mapped.value
                            assertTrue(result == 2 || result == 4)
                        }
                    }
                }
            }
        }
        assertEquals(2, mapped.value)
    }

    @Test
    fun `concurrent self-unsubscription is thread-safe`() {
        val source = DefaultMutableSignal(0)
        val unsubscribed = AtomicInt(0)
        val received = AtomicInt(0)

        repeat(10) { listener ->
            val ref = AtomicReference<UnSubscriber?>(null)
            val unsubscribe = source.subscribe { result ->
                received.incrementAndFetch()
                if (result.getOrThrow() > listener) {
                    ref.exchange(null)?.let { cancel ->
                        cancel()
                        unsubscribed.incrementAndFetch()
                    }
                }
            }
            ref.store(unsubscribe)
        }

        runConcurrently(4) {
            repeat(20) { source.update { it + 1 } }
        }

        assertEquals(80, source.value)
        assertEquals(10, unsubscribed.load())
        val before = received.load()
        source.value = 100
        assertEquals(before, received.load(), "A cancelled listener received a subsequent update")
    }
}
