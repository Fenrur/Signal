package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.withLatestFrom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription
import kotlin.test.*

class DeferredDemandTest {
    private class Probe<T> : Subscriber<T> {
        lateinit var subscription: Subscription
        val values = mutableListOf<T>()
        val errors = mutableListOf<Throwable>()
        var completions = 0
        override fun onSubscribe(s: Subscription) { subscription = s }
        override fun onNext(item: T) { values.add(item) }
        override fun onError(error: Throwable) { errors.add(error) }
        override fun onComplete() { completions++ }
    }

    private fun <T> Signal<T>.probe() = Probe<T>().also { asReactiveStreamsPublisher().subscribe(it) }

    @Test fun firstRequestSamplesCurrentWithLatestFromEvenWithoutPrimaryEmission() {
        val primary = mutableSignalOf(1)
        val secondary = mutableSignalOf(10)
        val signal = primary.withLatestFrom(secondary)
        val observer = signal.probe()
        try {
            secondary.value = 20
            assertEquals(1 to 20, signal.value)
            observer.subscription.request(1)
            assertEquals(listOf(1 to 20), observer.values)
        } finally { observer.subscription.cancel() }
    }

    @Test fun firstRequestReadsCurrentFlowBeforeCollectorRuns() = runTest {
        val state = MutableStateFlow(1)
        val signal = state.asSignal(backgroundScope)
        val observer = signal.probe()
        try {
            state.value = 2
            observer.subscription.request(1)
            testScheduler.runCurrent()
            assertEquals(2, signal.value)
            assertEquals(listOf(2), observer.values)
        } finally { observer.subscription.cancel(); signal.close() }
    }

    @Test fun firstRequestInBatchDoesNotConsumeDemandWithStaleValue() {
        val signal = mutableSignalOf(1)
        val observer = signal.probe()
        try {
            batch {
                signal.value = 2
                assertEquals(2, signal.value)
                observer.subscription.request(1)
            }
            assertEquals(listOf(2), observer.values)
        } finally { observer.subscription.cancel() }
    }

    @Test fun deferredRequestAfterBatchIsCurrentAndStillRespectsDemand() {
        val signal = mutableSignalOf(1)
        val observer = signal.probe()
        try {
            batch { signal.value = 2; signal.value = 3 }
            assertTrue(observer.values.isEmpty())
            observer.subscription.request(1)
            signal.value = 4
            observer.subscription.request(1)
            signal.value = 5
            assertEquals(listOf(3, 5), observer.values)
        } finally { observer.subscription.cancel() }
    }

    @Test fun delayedTwoCreditsDoNotDuplicateBatchedSample() {
        val source = mutableSignalOf(1)
        val sink = source.probe()
        batch {
            source.value = 2
            sink.subscription.request(2)
        }
        source.value = 3
        assertEquals(listOf(2, 3), sink.values)
        sink.subscription.cancel()
    }

    @Test fun requestInsideRoundTripSeesBothRevisions() {
        val source = mutableSignalOf(1)
        val sink = source.probe()
        batch {
            source.value = 2
            sink.subscription.request(2)
            source.value = 1
        }
        assertEquals(listOf(2, 1), sink.values)
        sink.subscription.cancel()
    }

    @Test fun pendingPublisherKeepsDemandForFirstRealItems() {
        lateinit var emit: Subscriber<in Int>
        val signal = org.reactivestreams.Publisher<Int> {
            emit = it
            it.onSubscribe(object : Subscription {
                override fun request(n: Long) = Unit
                override fun cancel() = Unit
            })
        }.asSignal()
        val sink = signal.probe()
        sink.subscription.request(2)
        emit.onNext(4)
        emit.onNext(5)
        assertEquals(listOf(4, 5), sink.values)
        assertTrue(sink.errors.isEmpty())
        sink.subscription.cancel()
    }

    @Test fun writeDuringFirstSampleCannotReplayAnOlderValue() {
        val source = mutableSignalOf(1)
        val entered = TestCountDownLatch(1)
        val written = TestCountDownLatch(1)
        val facade = object : Signal<Int> by source {
            override val value: Int
                get() {
                    val previous = source.value
                    if (previous == 1) {
                        entered.countDown()
                        check(written.await(5_000))
                    }
                    return previous
                }
        }
        val sink = facade.probe()
        try {
            runConcurrently(2) { index ->
                if (index == 0) sink.subscription.request(2)
                else {
                    check(entered.await(5_000))
                    source.value = 2
                    written.countDown()
                }
            }
            source.value = 3
            source.value = 4
            assertEquals(listOf(2, 3), sink.values)
            assertTrue(sink.errors.isEmpty())
        } finally {
            sink.subscription.cancel()
        }
    }
}
