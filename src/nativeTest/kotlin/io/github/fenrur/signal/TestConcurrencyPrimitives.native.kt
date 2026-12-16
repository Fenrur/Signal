package io.github.fenrur.signal

import kotlin.concurrent.atomics.*
import kotlin.time.TimeSource
import kotlinx.coroutines.*

actual class TestCountDownLatch actual constructor(count: Int) {
    private val remaining = AtomicInt(count)

    actual fun countDown() {
        remaining.decrementAndFetch()
    }

    actual fun await(timeoutMs: Long): Boolean {
        val mark = TimeSource.Monotonic.markNow()
        while (remaining.load() > 0) {
            if (mark.elapsedNow().inWholeMilliseconds >= timeoutMs) return false
        }
        return true
    }
}

actual fun testSleep(ms: Long) {
    val mark = TimeSource.Monotonic.markNow()
    while (mark.elapsedNow().inWholeMilliseconds < ms) {
        // spin
    }
}

@OptIn(DelicateCoroutinesApi::class)
actual fun testThread(start: Boolean, block: () -> Unit): TestThread {
    val mode = if (start) CoroutineStart.DEFAULT else CoroutineStart.LAZY
    return TestThread(GlobalScope.launch(Dispatchers.Default, start = mode) { block() })
}

actual class TestThread(private val job: Job) {
    actual fun start() {
        check(job.start()) { "Worker has already started" }
    }

    actual fun join(timeoutMs: Long) {
        runBlocking {
            withTimeout(timeoutMs) { job.join() }
        }
        check(!job.isCancelled) { "Worker did not complete successfully" }
    }
}
