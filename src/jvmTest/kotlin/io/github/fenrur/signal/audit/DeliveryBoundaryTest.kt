package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.map
import java.util.concurrent.CountDownLatch
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.test.*

class DeliveryBoundaryTest {
    private class Row(val id: Int, val compare: () -> Unit) {
        override fun hashCode() = id
        override fun equals(other: Any?): Boolean {
            if (id == 0 && other is Row && other.id == 1) compare()
            return other is Row && id == other.id
        }
    }

    private fun runCase(termination: String) {
        val compared = CountDownLatch(1)
        val release = CountDownLatch(1)
        val timedOut = AtomicBoolean(false)
        val source = mutableSignalOf(0)
        val view = source.map { id ->
            Row(id) {
                compared.countDown()
                if (!release.await(10, TimeUnit.SECONDS)) timedOut.set(true)
            }
        }
        val seen = mutableListOf<Int>()
        val cancel = view.subscribe { seen.add(it.getOrThrow().id) }
        val writer = FutureTask<Unit> { source.value = 1 }
        Thread(writer, "delivery-test").apply { isDaemon = true }.start()
        try {
            assertTrue(compared.await(5, TimeUnit.SECONDS))
            assertEquals(listOf(0), seen)
            when (termination) {
                "cancel" -> cancel()
                "close" -> view.close()
            }
        } finally { release.countDown() }
        writer.get(10, TimeUnit.SECONDS)
        cancel()
        assertFalse(timedOut.get(), "Comparison was released by timeout")
        assertEquals(if (termination == "active") listOf(0, 1) else listOf(0), seen)
    }

    @Test fun activeReceivesChangedValue() = runCase("active")
    @Test fun cancelledBeforeCallbackStarts() = runCase("cancel")
    @Test fun closedBeforeCallbackStarts() = runCase("close")
}
