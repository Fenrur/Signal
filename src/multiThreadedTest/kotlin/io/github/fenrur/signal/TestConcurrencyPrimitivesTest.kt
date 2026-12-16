package io.github.fenrur.signal

import kotlin.concurrent.atomics.AtomicInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class TestConcurrencyPrimitivesTest {
    @Test
    fun workerFailureReachesTheTestAfterOtherWorkersFinish() {
        val failure = IllegalStateException("Worker failure")
        val completed = AtomicInt(0)
        val actual = assertFailsWith<IllegalStateException> {
            runConcurrently(4) { worker ->
                if (worker == 0) throw failure
                completed.addAndFetch(1)
            }
        }
        assertSame(failure, actual)
        assertEquals(3, completed.load())
    }

    @Test
    fun joinRejectsAnUnfinishedWorker() {
        val release = TestCountDownLatch(1)
        val worker = testThread { release.await(10_000) }
        try {
            assertFailsWith<IllegalStateException> { worker.join(1) }
        } finally {
            release.countDown()
            worker.join(10_000)
        }
    }
}
