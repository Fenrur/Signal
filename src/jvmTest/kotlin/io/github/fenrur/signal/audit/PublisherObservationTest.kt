package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.flatten
import io.github.fenrur.signal.operators.map
import org.reactivestreams.Publisher
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription
import java.util.concurrent.Flow
import kotlin.test.*

class PublisherObservationTest {
    private class Sink(private val start: (Subscription) -> Unit = {}) : Subscriber<Int> {
        val events = mutableListOf<Int>()
        val errors = mutableListOf<Throwable>()
        val order = mutableListOf<String>()
        lateinit var handle: Subscription
        override fun onSubscribe(s: Subscription) {
            handle = s
            start(s)
            assertTrue(order.isEmpty(), "Delivery inside onSubscribe")
        }
        override fun onNext(value: Int) { events.add(value); order.add("next") }
        override fun onError(error: Throwable) { errors.add(error); order.add("error") }
        override fun onComplete() { order.add("complete") }
    }

    private fun requestInsideOnSubscribe(credits: Long, projected: Boolean, batched: Boolean) {
        val input = mutableSignalOf(1)
        val view = if (projected) input.map { it } else input
        val sink = Sink { subscription ->
            fun change() {
                subscription.request(credits)
                input.value = 2
            }
            if (batched) batch { change() } else change()
        }
        view.asReactiveStreamsPublisher().subscribe(sink)
        input.value = 3
        sink.handle.cancel()
        assertTrue(sink.errors.isEmpty())
        assertEquals(listOf(1, 2).take(credits.toInt()), sink.events)
    }

    @Test fun oneCreditCapturesTheFirstRequestedValue() = requestInsideOnSubscribe(1, false, false)
    @Test fun twoCreditsRetainBothValues() = requestInsideOnSubscribe(2, false, false)
    @Test fun initialDemandSamplesAProjection() = requestInsideOnSubscribe(1, true, false)
    @Test fun batchInsideOnSubscribeKeepsTheFirstSample() = requestInsideOnSubscribe(1, false, true)

    @Test
    fun cancellationBeforeReturnDiscardsTheReservedSample() {
        val input = mutableSignalOf(1)
        val sink = Sink { it.request(1); it.cancel(); input.value = 2 }
        input.asReactiveStreamsPublisher().subscribe(sink)
        assertTrue(sink.events.isEmpty() && sink.errors.isEmpty())
    }

    @Test
    fun firstSamplePrecedesAFailureDuringOnSubscribe() {
        val source = mutableSignalOf(1)
        val failure = IllegalStateException("projection failed")
        val mapped = source.map { if (it == 2) throw failure else it }
        val sink = Sink { it.request(1); source.value = 2 }
        mapped.asReactiveStreamsPublisher().subscribe(sink)
        assertEquals(listOf(1), sink.events)
        assertSame(failure, sink.errors.single())
        assertEquals(listOf("next", "error"), sink.order)
    }

    @Test
    fun firstSamplePrecedesClosureDuringOnSubscribe() {
        val source = mutableSignalOf(1)
        val sink = Sink { it.request(1); source.close() }
        source.asReactiveStreamsPublisher().subscribe(sink)
        assertEquals(listOf(1), sink.events)
        assertEquals(listOf("next", "complete"), sink.order)
    }

    private class Input : Flow.Publisher<Int>, Publisher<Int>, Flow.Subscription, Subscription {
        var requests = 0
        var cancellations = 0
        lateinit var emit: (Int?) -> Unit

        override fun subscribe(observer: Flow.Subscriber<in Int>) {
            emit = { observer.onNext(it) }
            observer.onSubscribe(this)
        }
        override fun subscribe(observer: Subscriber<in Int>) {
            emit = { observer.onNext(it) }
            observer.onSubscribe(this)
        }
        override fun request(n: Long) { requests++ }
        override fun cancel() { cancellations++ }
    }

    @Test
    fun anIdleReadDoesNotStartAnObsoletePublisher() {
        val input = Input()
        val previous = input.asJdkPublisher(initial = 1)
        val selector = mutableSignalOf<Signal<Int>>(previous)
        val view = selector.flatten()
        assertEquals(1, view.value)
        selector.value = signalOf(2)
        val seen = mutableListOf<Result<Int>>()
        view.subscribe { seen.add(it) }.invoke()
        assertEquals(listOf(Result.success(2)), seen)
        assertEquals(0, input.requests)
        assertEquals(0, input.cancellations)
        previous.close()
    }

    private fun deferredFailure(jdk: Boolean, keepHealthy: Boolean) {
        val input = Input()
        val signal = if (jdk) input.asJdkPublisher() else input.asSignal()
        val failed = mutableListOf<Result<Int>>()
        val healthy = mutableListOf<Result<Int>>()
        val stop = signal.subscribe {
            failed.add(it)
            error("first callback")
        }
        val cancel = if (keepHealthy) signal.subscribe { healthy.add(it) } else null
        input.emit(1)
        input.emit(2)
        input.emit(3)
        assertEquals(listOf(Result.success(1)), failed)
        assertEquals(if (keepHealthy) 0 else 1, input.cancellations)
        if (keepHealthy) assertEquals(listOf(1, 2, 3), healthy.map { it.getOrThrow() })
        stop()
        cancel?.invoke()
        assertEquals(1, input.cancellations)
        signal.close()
    }

    @Test fun failingFirstJdkCallbackDisconnectsWhenIdle() = deferredFailure(true, false)
    @Test fun failingFirstReactiveCallbackDisconnectsWhenIdle() = deferredFailure(false, false)
    @Test fun failingFirstJdkCallbackPreservesOtherListeners() = deferredFailure(true, true)
    @Test fun failingFirstReactiveCallbackPreservesOtherListeners() = deferredFailure(false, true)

    private fun invalidNull(jdk: Boolean) {
        val input = Input()
        val signal: Signal<Int> = if (jdk) input.asJdkPublisher() else input.asSignal()
        val seen = mutableListOf<Result<Int>>()
        val stop = signal.subscribe { seen.add(it) }
        input.emit(null)
        input.emit(2)
        val failure = assertIs<NullPointerException>(seen.single().exceptionOrNull())
        assertSame(failure, assertFailsWith<NullPointerException> { signal.value })
        stop()
        assertEquals(1, input.cancellations)
        signal.close()
    }

    @Test fun jdkNullElementIsRejectedAndCancelled() = invalidNull(true)
    @Test fun reactiveNullElementIsRejectedAndCancelled() = invalidNull(false)

    @Test
    fun wrappedWaitingStatePreservesDemand() {
        val input = Input()
        val source = input.asSignal()
        val facade = object : Signal<Int> by source {
            override val value: Int get() = try {
                source.value
            } catch (error: IllegalStateException) {
                throw IllegalStateException("Still waiting", error)
            }
        }
        val sink = Sink()
        facade.asReactiveStreamsPublisher().subscribe(sink)
        sink.handle.request(2)
        input.emit(42)
        input.emit(43)
        sink.handle.cancel()
        assertTrue(sink.errors.isEmpty())
        assertEquals(listOf(42, 43), sink.events)
    }

    @Test
    fun unrelatedIllegalStateExceptionIsTerminal() {
        val failure = IllegalStateException("Not a transient read")
        val fault = object : Signal<Int> by signalOf(1) {
            override val value: Int get() = throw failure
        }
        val sink = Sink()
        fault.asReactiveStreamsPublisher().subscribe(sink)
        sink.handle.request(1)
        assertSame(failure, sink.errors.single())
        assertTrue(sink.events.isEmpty())
    }
}
