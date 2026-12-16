package io.github.fenrur.signal

import kotlin.concurrent.atomics.AtomicReference
import kotlin.time.TimeSource

/**
 * A simple countdown latch for coordinating threads in tests.
 */
expect class TestCountDownLatch(count: Int) {
    fun countDown()
    fun await(timeoutMs: Long): Boolean
}

/**
 * Sleeps the current thread for the given number of milliseconds.
 */
expect fun testSleep(ms: Long)

/**
 * Creates and optionally starts a new thread.
 */
expect fun testThread(start: Boolean = true, block: () -> Unit): TestThread

/**
 * A thread handle for joining.
 */
expect class TestThread {
    fun start()
    fun join(timeoutMs: Long)
}

/** Release workers together and surface their first failure after joining the group. */
internal fun runConcurrently(count: Int, timeoutMs: Long = 10_000, block: (Int) -> Unit) {
    val start = TestCountDownLatch(1)
    val failure = AtomicReference<Throwable?>(null)
    val workers = List(count) { index ->
        testThread {
            try {
                check(start.await(timeoutMs)) { "Worker $index timed out waiting to start" }
                block(index)
            } catch (error: Throwable) {
                failure.compareAndSet(null, error)
            }
        }
    }

    val mark = TimeSource.Monotonic.markNow()
    start.countDown()
    for (worker in workers) {
        val remaining = timeoutMs - mark.elapsedNow().inWholeMilliseconds
        check(remaining > 0) { "Workers did not finish in ${timeoutMs}ms" }
        worker.join(remaining)
    }
    failure.load()?.let { throw it }
}
