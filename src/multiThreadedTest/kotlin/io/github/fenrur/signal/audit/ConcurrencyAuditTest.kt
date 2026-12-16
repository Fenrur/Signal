package io.github.fenrur.signal.audit

import io.github.fenrur.signal.asSignal
import io.github.fenrur.signal.batch
import io.github.fenrur.signal.bindableMutableSignalOf
import io.github.fenrur.signal.mutableSignalOf
import io.github.fenrur.signal.operators.bimap
import io.github.fenrur.signal.operators.combine
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.TestCountDownLatch
import io.github.fenrur.signal.testThread
import io.github.fenrur.signal.impl.CopyOnWriteArrayList
import io.github.fenrur.signal.operators.onEach
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow

class ConcurrencyAuditTest {
    // Synchronize with explicit events instead of sleeps.
    // Assert outside callbacks because the library isolates their exceptions.
    private class Gate {
        private val entered = TestCountDownLatch(1)
        private val resume = TestCountDownLatch(1)
        private val expired = AtomicBoolean(false)

        fun pause() {
            entered.countDown()
            expired.store(!resume.await(10_000))
        }

        fun interleave(worker: () -> Unit, duringPause: (finish: () -> Unit) -> Unit) {
            val done = TestCountDownLatch(1)
            val failure = AtomicReference<Throwable?>(null)
            testThread {
                try { worker() }
                catch (t: Throwable) { failure.store(t) }
                finally { done.countDown() }
            }
            var finished = false
            fun finish() {
                if (finished) return
                finished = true
                resume.countDown()
                check(done.await(10_000)) { "Worker did not finish" }
                failure.load()?.let { throw it }
                check(!expired.load()) { "Callback timed out" }
            }
            try {
                check(entered.await(5_000)) { "Worker did not reach the barrier" }
                duringPause(::finish)
            } finally {
                finish()
            }
        }
    }

    @Test
    fun diamondMustConvergeAfterOverlappingWrites() {
        val gate = Gate()
        val source = mutableSignalOf(0)
        val left = source.map { if (it == 1) gate.pause(); it }
        val right = source.map { it }
        val result = combine(left, right) { a, b -> a to b }
        val seen = CopyOnWriteArrayList<Pair<Int, Int>>()
        result.subscribe { seen.add(it.getOrThrow()) }

        gate.interleave({ source.value = 1 }) { source.value = 2 }

        val final = result.value
        assertEquals(2 to 2, final, "Source=${source.value}, emissions=$seen")
        assertTrue(seen.all { it.first == it.second }, "Emissions=$seen")
        assertEquals(final, seen.last())
    }

    @Test
    fun subscribeMustNotLoseWriteDuringInitialCallback() {
        val gate = Gate()
        val source = mutableSignalOf(0)
        val seen = CopyOnWriteArrayList<Int>()
        gate.interleave({
            source.subscribe {
                val v = it.getOrThrow()
                seen.add(v)
                if (v == 0) gate.pause()
            }
        }) { source.value = 1 }

        assertEquals(listOf(0, 1), seen.toList(), "Source=${source.value}")
    }

    @Test
    fun replacingLastSubscriberMustKeepDerivedSignalConnected() {
        val gate = Gate()
        val source = mutableSignalOf(0)
        val derived = source.map { it }
        val removeFirst = derived.subscribe { }
        val seen = CopyOnWriteArrayList<Int>()
        gate.interleave({
            derived.subscribe {
                val v = it.getOrThrow()
                seen.add(v)
                if (v == 0) gate.pause()
            }
        }) { removeFirst() }

        // Both operations have finished before the first write.
        source.value = 1
        source.value = 2
        assertEquals(listOf(0, 1, 2), seen.toList(), "Source=${source.value}")
    }

    @Test
    fun anotherThreadsFlushMustNotExposeAnOpenBatch() {
        val gate = Gate()
        val unrelated = mutableSignalOf(0)
        unrelated.subscribe { if (it.getOrThrow() == 1) gate.pause() }
        val a = mutableSignalOf(0)
        val b = mutableSignalOf(0)
        val result = combine(a, b) { x, y -> x to y }
        val seen = CopyOnWriteArrayList<Pair<Int, Int>>()
        result.subscribe { seen.add(it.getOrThrow()) }

        gate.interleave({ unrelated.value = 1 }) { finish ->
            batch {
                a.value = 1
                finish()
                b.value = 1
            }
        }

        assertEquals(listOf(0 to 0, 1 to 1), seen.toList())
    }

    @Test
    fun closeDuringBindMustNotLeaveLiveBinding() {
        val gate = Gate()
        val target = bindableMutableSignalOf<Int>(takeOwnership = true)
        val incoming = mutableSignalOf(7).bimap(
            forward = { gate.pause(); it },
            reverse = { it }
        )
        try {
            gate.interleave({ target.bindTo(incoming) }) { target.close() }
            target.close()
            assertTrue(target.isClosed)
            assertFalse(target.isBound(), "Source still open=${!incoming.isClosed}")
        } finally {
            incoming.close()
        }
    }

    @Test
    fun stateFlowImmediateResumptionMustNotDuplicateSelfWrites() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val flow = MutableStateFlow(0)
        val signal = flow.asSignal(scope)
        val seen = CopyOnWriteArrayList<Int>()
        try {
            signal.subscribe { seen.add(it.getOrThrow()) }
            signal.value = 1
            assertEquals(listOf(0, 1), seen.toList())
        } finally {
            signal.close()
            scope.cancel()
        }
    }

    @Test
    fun twoReadersOfTheSameRevisionRunOnEachOnlyOnce() {
        val gate = Gate()
        val calls = AtomicInt(0)
        val x = mutableSignalOf(0)
        val tapped = x.onEach {
            if (it == 1 && calls.addAndFetch(1) == 1) gate.pause()
        }
        x.value = 1
        gate.interleave({ assertEquals(1, tapped.value) }) {
            assertEquals(1, tapped.value)
        }
        assertEquals(1, calls.load())
    }

    @Test
    fun subscriptionDuringFailedActionObservesFailureAndRecovery() {
        val gate = Gate()
        val x = mutableSignalOf(0)
        val signal = x.onEach {
            if (it == 1) {
                gate.pause()
                error("failed action")
            }
        }
        x.value = 1
        val direct = CopyOnWriteArrayList<Int?>()
        val downstream = CopyOnWriteArrayList<Int?>()
        gate.interleave({
            assertEquals("failed action", runCatching { signal.value }.exceptionOrNull()?.message)
        }) {
            signal.subscribe { direct.add(it.getOrNull()) }
            signal.map { it + 1 }.subscribe { downstream.add(it.getOrNull()) }
        }
        assertTrue(runCatching { signal.value }.isFailure)
        x.value = 2
        assertEquals(listOf(1, null, 2), direct.toList())
        assertEquals(listOf(2, null, 3), downstream.toList())
    }

    @Test
    fun atomicCounterControl() {
        val x = mutableSignalOf(0)
        val start = TestCountDownLatch(1)
        val done = TestCountDownLatch(8)
        val failure = AtomicReference<Throwable?>(null)
        repeat(8) {
            testThread {
                try {
                    check(start.await(10_000))
                    repeat(5_000) { x.update { it + 1 } }
                } catch (t: Throwable) {
                    failure.store(t)
                } finally {
                    done.countDown()
                }
            }
        }
        start.countDown()
        check(done.await(15_000))
        failure.load()?.let { throw it }
        assertEquals(40_000, x.value)
    }
}
