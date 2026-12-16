package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.zip
import kotlin.concurrent.atomics.AtomicReference
import kotlin.test.*

class DiamondTest {
    private class View(val raw: MutableSignal<Int>, val stable: Boolean): Signal<Int> by raw {
        override fun hashCode() = if (stable) 0 else value.hashCode()
        override fun equals(other: Any?) = other is View && stable == other.stable && other.value == value
    }

    private fun sample(stable: Boolean) {
        val raw = mutableSignalOf(0)
        val view = View(raw, stable)
        val entered = TestCountDownLatch(1)
        val sent = TestCountDownLatch(1)
        val failed = AtomicReference<Throwable?>(null)
        val left = view.map { v ->
            if (v == 1) {
                entered.countDown()
                check(sent.await(10000))
            }
            v
        }
        val right = view.map { it }
        val pair = zip(left, right)
        raw.value = 1
        val writer = testThread {
            try {
                check(entered.await(10000))
                raw.value = 2
            } catch (t: Throwable) {
                failed.store(t)
            } finally { sent.countDown() }
        }
        val current = try { pair.value } finally { writer.join(12000) }
        failed.load()?.let { throw it }
        assertEquals(1 to 1, current)
        assertEquals(2 to 2, pair.value)
    }

    @Test fun changingStructuralHashKeepsOneSample() = sample(false)
    @Test fun controlStableHash() = sample(true)
}
