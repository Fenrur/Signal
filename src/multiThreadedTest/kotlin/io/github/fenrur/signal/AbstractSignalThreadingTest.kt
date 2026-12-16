package io.github.fenrur.signal

import kotlin.test.*

/**
 * Abstract threading tests for [Signal] interface.
 * Runs on JVM + Native (multi-threaded platforms).
 */
abstract class AbstractSignalThreadingTest<S : Signal<Int>> {

    protected abstract fun createSignal(initial: Int): S

    @Test
    fun `concurrent subscriptions are safe`() {
        val signal = createSignal(42)
        runConcurrently(10, timeoutMs = 5_000) {
            val unsubscribe = signal.subscribe { }
            testSleep(10)
            unsubscribe()
        }
    }

    @Test
    fun `concurrent reads are safe`() {
        val signal = createSignal(42)
        runConcurrently(100, timeoutMs = 5_000) {
            repeat(100) { assertEquals(42, signal.value) }
        }
    }
}
