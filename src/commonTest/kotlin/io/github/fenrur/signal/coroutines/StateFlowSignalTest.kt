package io.github.fenrur.signal.coroutines

import io.github.fenrur.signal.asSignal
import io.github.fenrur.signal.batch
import io.github.fenrur.signal.operators.combine
import io.github.fenrur.signal.operators.map
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class StateFlowSignalTest {
    private fun returnToPreviousValue(readOnly: Boolean, localWrite: Boolean) = runTest {
        val flow = MutableStateFlow(1)
        val writable = if (readOnly) null else flow.asSignal(backgroundScope)
        val signal = writable ?: flow.asStateFlow().asSignal(backgroundScope)
        val direct = mutableListOf<Result<Int>>()
        val derived = mutableListOf<Result<Int>>()
        val stop = signal.subscribe { direct.add(it) }
        val cancel = signal.map { it * 2 }.subscribe { derived.add(it) }
        testScheduler.runCurrent()
        assertEquals(1, flow.subscriptionCount.value)
        if (localWrite) checkNotNull(writable).value = 2
        else {
            flow.value = 2
            assertEquals(2, signal.value)
        }
        flow.value = 1
        testScheduler.runCurrent()
        // Check the emitted values before any read can refresh the relay.
        assertEquals(listOf(1, 2, 1), direct.map { it.getOrThrow() })
        assertEquals(listOf(2, 4, 2), derived.map { it.getOrThrow() })
        assertEquals(1, flow.subscriptionCount.value)
        stop()
        cancel()
        testScheduler.runCurrent()
        assertEquals(0, flow.subscriptionCount.value)
        signal.close()
    }

    @Test fun localWriteCanBeReversedBeforeCollection() = returnToPreviousValue(false, true)
    @Test fun writablePullCanBeReversedBeforeCollection() = returnToPreviousValue(false, false)
    @Test fun readOnlyPullCanBeReversedBeforeCollection() = returnToPreviousValue(true, false)

    @Test
    fun derivedReadsRefreshBothAdaptersWithoutStartingCollection() = runTest {
        val flow = MutableStateFlow<Int?>(1)
        val readOnly = flow.asStateFlow().asSignal(backgroundScope)
        val writable = flow.asSignal(backgroundScope)
        val left = readOnly.map { it?.times(2) }
        val right = writable.map { it?.times(3) }

        flow.value = null
        assertEquals(null, left.value)
        assertEquals(null, right.value)
        flow.value = 2
        assertEquals(4, left.value)
        assertEquals(6, right.value)
        testScheduler.runCurrent()
        assertEquals(0, flow.subscriptionCount.value)
    }

    @Test
    fun pullingBeforeCollectionDoesNotReplayOrMixFlowValues() = runTest {
        val flow = MutableStateFlow(1)
        val signal = flow.asStateFlow().asSignal(backgroundScope)
        val pair = combine(signal, signal.map { it * 2 }) { x, y -> x to y }
        val events = mutableListOf<Pair<Int, Int>>()
        pair.subscribe { events.add(it.getOrThrow()) }
        testScheduler.runCurrent()

        flow.value = 2
        assertEquals(2 to 4, pair.value)
        testScheduler.runCurrent()
        assertEquals(listOf(1 to 2, 2 to 4), events.toList())
        signal.close()
    }

    @Test
    fun localUpdatesStartFromPendingExternalValueAndRespectBatch() = runTest {
        val flow = MutableStateFlow(0)
        val signal = flow.asSignal(backgroundScope)
        val events = mutableListOf<Int>()
        signal.subscribe { events.add(it.getOrThrow()) }
        testScheduler.runCurrent()

        batch {
            signal.value = 1
            flow.value = 5
            signal.update { it + 1 }
            assertEquals(6, flow.value)
            assertEquals(listOf(0), events.toList())
        }
        assertEquals(listOf(0, 6), events.toList())
        testScheduler.runCurrent()
        assertEquals(listOf(0, 6), events.toList())
        signal.close()
    }

    @Test
    fun immediateCollectorPreservesReentrantExternalWriteWithoutNestedNotification() {
        val scope = CoroutineScope(Dispatchers.Unconfined)
        val flow = MutableStateFlow(0)
        val signal = flow.asSignal(scope)
        val events = mutableListOf<Pair<Int, Int>>()
        var depth = 0
        try {
            signal.subscribe { result ->
                val value = result.getOrThrow()
                events.add(value to ++depth)
                if (value == 1) flow.value = 2
                depth--
            }
            signal.update { it + 1 }
            assertEquals(listOf(0 to 1, 1 to 1, 2 to 1), events.toList())
            assertEquals(2, signal.value)
        } finally {
            signal.close()
            scope.cancel()
        }
    }

    @Test
    fun directAndDerivedSubscribersShareOneCollectorAcrossRestarts() = runTest {
        val flow = MutableStateFlow(0)
        val signal = flow.asSignal(backgroundScope)
        val derived = signal.map { it + 1 }
        val first = signal.subscribe { }
        val second = derived.subscribe { }
        testScheduler.runCurrent()
        assertEquals(1, flow.subscriptionCount.value)
        first()
        first()
        testScheduler.runCurrent()
        assertEquals(1, flow.subscriptionCount.value)
        second()
        testScheduler.runCurrent()
        assertEquals(0, flow.subscriptionCount.value)

        flow.value = 10
        val events = mutableListOf<Int>()
        signal.subscribe { events.add(it.getOrThrow()) }
        testScheduler.runCurrent()
        assertEquals(listOf(10), events.toList())
        assertEquals(1, flow.subscriptionCount.value)
        signal.close()
        signal.value = 11
        testScheduler.runCurrent()
        assertEquals(10, flow.value)
        assertEquals(0, flow.subscriptionCount.value)
    }

    @Test
    fun failedInitialListenerAndCloseDuringSubscriptionLeaveNoCollector() = runTest {
        val flow = MutableStateFlow(0)
        val signal = flow.asStateFlow().asSignal(backgroundScope)
        val first = signal.subscribe { }
        testScheduler.runCurrent()
        assertEquals(1, flow.subscriptionCount.value)
        assertFailsWith<IllegalStateException> {
            signal.subscribe {
                first()
                error("Initial callback failed")
            }
        }
        testScheduler.runCurrent()
        assertEquals(0, flow.subscriptionCount.value)
        signal.subscribe { signal.close() }
        testScheduler.runCurrent()
        assertEquals(0, flow.subscriptionCount.value)
    }
}
