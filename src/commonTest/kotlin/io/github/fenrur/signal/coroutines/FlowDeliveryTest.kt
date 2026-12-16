package io.github.fenrur.signal.coroutines

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.map
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class FlowDeliveryTest {
    @Test
    fun aSlowCollectorReceivesTheNewestState() = runTest {
        val x = mutableSignalOf(0)
        val release = CompletableDeferred<Unit>()
        val states = mutableListOf<Int>()
        val results = mutableListOf<Result<Int>>()
        val valuesJob = backgroundScope.launch {
            x.asFlow().collect { states.add(it); release.await() }
        }
        val resultsJob = backgroundScope.launch {
            x.asResultFlow().collect { results.add(it); release.await() }
        }
        testScheduler.runCurrent()
        assertEquals(0, states.single())
        assertEquals(0, results.single().getOrThrow())
        for (i in 1..512) x.value = i
        release.complete(Unit)
        testScheduler.runCurrent()
        assertEquals(512, states.last())
        assertEquals(512, results.last().getOrThrow())
        x.close()
        testScheduler.runCurrent()
        assertTrue(valuesJob.isCompleted && resultsJob.isCompleted)
    }

    @Test
    fun latestErrorSurvivesOverflowAndResultFlowCanRecover() = runTest {
        val source = mutableSignalOf(0)
        val failure = IllegalStateException("bad")
        val checked = source.map { if (it == 512) throw failure else it }
        val results = mutableListOf<Result<Int>>()
        var terminal: Throwable? = null
        backgroundScope.launch { checked.asResultFlow().collect { results.add(it) } }
        backgroundScope.launch {
            terminal = runCatching { checked.asFlow().collect {} }.exceptionOrNull()
        }
        testScheduler.runCurrent()
        for (i in 1..512) source.value = i
        testScheduler.runCurrent()
        assertEquals(failure.message, terminal?.message)
        assertSame(failure, results.last().exceptionOrNull())
        source.value = 513
        testScheduler.runCurrent()
        assertEquals(513, results.last().getOrThrow())
    }

    @Test
    fun builtInSignalsCompleteAndReleaseObserversWhenClosed() = runTest {
        val backing = MutableStateFlow(1)
        val sources = listOf<Signal<Int>>(
            signalOf(1), mutableSignalOf(1), mutableSignalOf(1).map { it },
            bindableSignalOf(1), bindableMutableSignalOf(1), backing.asSignal(backgroundScope)
        )
        for (source in sources) {
            val values = mutableListOf<Int>()
            val collector = backgroundScope.launch { source.asFlow().toList(values) }
            testScheduler.runCurrent()
            assertEquals(listOf(1), values)
            source.close()
            testScheduler.runCurrent()
            assertTrue(collector.isCompleted, "Collector still active for $source")
            assertTrue(source.asFlow().toList().isEmpty())
        }
        assertEquals(0, backing.subscriptionCount.value)
    }

    @Test
    fun closeCallbacksAreIndependentAndCancellable() {
        val source = mutableSignalOf(0)
        assertIs<CloseObservable>(source)
        var calls = 0
        val callback = { calls++; Unit }
        val unregister = source.onClose(callback)
        source.onClose { error("one listener failed") }
        source.onClose(callback)
        unregister()
        source.close()
        source.close()
        assertEquals(1, calls)
        source.onClose(callback)
        assertEquals(2, calls)
    }
}
