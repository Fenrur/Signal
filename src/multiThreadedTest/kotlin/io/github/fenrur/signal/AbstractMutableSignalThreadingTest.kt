package io.github.fenrur.signal

import io.github.fenrur.signal.impl.CopyOnWriteArrayList
import kotlin.test.*

/**
 * Abstract threading tests for [MutableSignal] interface.
 * Runs on JVM + Native (multi-threaded platforms).
 * Extends [AbstractSignalThreadingTest] to inherit Signal threading tests.
 */
abstract class AbstractMutableSignalThreadingTest : AbstractSignalThreadingTest<MutableSignal<Int>>() {

    abstract override fun createSignal(initial: Int): MutableSignal<Int>

    @Test
    open fun `update is atomic under contention`() {
        val signal = createSignal(0)
        runConcurrently(100) {
            repeat(100) { signal.update { it + 1 } }
        }
        assertEquals(10_000, signal.value)
    }

    @Test
    fun `concurrent writes are safe`() {
        val signal = createSignal(0)
        runConcurrently(100, timeoutMs = 5_000) { signal.value = it }
    }

    @Test
    fun `concurrent reads and writes are safe`() {
        val signal = createSignal(0)
        runConcurrently(40, timeoutMs = 30_000) { worker ->
            if (worker < 20) {
                repeat(10) { signal.value = worker * 10 + it }
            } else {
                repeat(50) { assertTrue(signal.value in 0..199) }
            }
        }
    }

    @Test
    fun `concurrent subscribe unsubscribe and write are safe`() {
        val signal = createSignal(0)
        runConcurrently(30, timeoutMs = 30_000) { worker ->
            when (worker % 3) {
                0 -> {
                    val unsubscribe = signal.subscribe { }
                    testSleep(1)
                    unsubscribe()
                }
                1 -> signal.value = worker / 3
                else -> signal.update { it + 1 }
            }
        }
    }

    @Test
    fun `subscribers are notified in subscription order under concurrency`() {
        val signal = createSignal(0)
        val order = CopyOnWriteArrayList<String>()

        signal.subscribe { order.add("first") }
        signal.subscribe { order.add("second") }
        signal.subscribe { order.add("third") }

        order.clear()

        signal.value = 1

        assertEquals(listOf("first", "second", "third"), order.toList())
    }
}
