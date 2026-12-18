package io.github.fenrur.signal.audit

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.mutableSignalOf
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.runConcurrently
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeliveryProgressTest {
    @Test
    fun unrelatedConcurrentWritesCannotPostponeEveryRead() {
        val source = mutableSignalOf(0)
        val unrelated = mutableSignalOf(0)
        val start = Semaphore(0)
        val written = Semaphore(0)
        val limit = 1_000
        var reads = 0
        val facade = object : Signal<Int> by source {
            override val value: Int get() {
                if (source.value == 1 && ++reads <= limit) {
                    start.release()
                    check(written.tryAcquire(5, TimeUnit.SECONDS))
                }
                return source.value
            }
        }
        val seen = mutableListOf<Result<Int>>()
        val stop = facade.map { it + 1 }.subscribe { seen.add(it) }
        runConcurrently(2) { worker ->
            if (worker == 0) {
                try {
                    source.value = 1
                } finally {
                    start.release(limit)
                }
            } else repeat(limit) {
                check(start.tryAcquire(5, TimeUnit.SECONDS))
                unrelated.update { it + 1 }
                written.release()
            }
        }
        stop()
        assertEquals(listOf(1, 2), seen.map { it.getOrThrow() })
        assertTrue(reads < limit, "Exhausted $limit independent writes before delivery")
    }
}
