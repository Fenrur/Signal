package io.github.fenrur.signal.reactive

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.SubscribeListener
import io.github.fenrur.signal.UnSubscriber
import io.github.fenrur.signal.asJdkPublisher
import io.github.fenrur.signal.asReactiveStreamsPublisher
import io.github.fenrur.signal.asSignal
import io.github.fenrur.signal.batch
import io.github.fenrur.signal.mutableSignalOf
import org.reactivestreams.Publisher
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription
import java.util.concurrent.Flow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class PublisherLifecycleTest {
    private class Probe<T>(
        private val demand: Long = Long.MAX_VALUE,
        private val afterNext: (Subscription) -> Unit = {}
    ) : Subscriber<T> {
        lateinit var subscription: Subscription
        val events = mutableListOf<String>()

        override fun onSubscribe(s: Subscription) {
            subscription = s
            if (demand > 0) s.request(demand)
        }

        override fun onNext(item: T) {
            events.add("next $item")
            afterNext(subscription)
            events.add("returned")
        }

        override fun onError(error: Throwable) {
            events.add("error ${error.javaClass.simpleName}")
        }

        override fun onComplete() {
            events.add("complete")
        }
    }

    private class TrackedSignal : Signal<Int> by mutableSignalOf(1) {
        var removals = 0

        override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
            listener(Result.success(value))
            return { removals++ }
        }
    }

    @Test
    fun cancelDuringInitialDeliveryDetachesExactlyOnce() {
        val source = TrackedSignal()
        val probe = Probe<Int> { it.cancel() }
        source.asReactiveStreamsPublisher().subscribe(probe)
        probe.subscription.cancel()
        probe.subscription.request(-1)
        assertEquals(1, source.removals)
        assertEquals(listOf("next 1", "returned"), probe.events)
    }

    @Test
    fun invalidDemandDuringDeliveryIsSerializedAndTerminal() {
        val source = TrackedSignal()
        val probe = Probe<Int> { it.request(0) }
        source.asReactiveStreamsPublisher().subscribe(probe)
        probe.subscription.request(1)
        probe.subscription.request(0)
        assertEquals(listOf("next 1", "returned", "error IllegalArgumentException"), probe.events)
        assertEquals(1, source.removals)
    }

    @Test
    fun sourceFailureDetachesAndPreventsFurtherDeliveries() {
        lateinit var emit: SubscribeListener<Int>
        var removals = 0
        val source = object : Signal<Int> by mutableSignalOf(0) {
            override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
                emit = listener
                return { removals++ }
            }
        }
        val probe = Probe<Int>()
        source.asReactiveStreamsPublisher().subscribe(probe)
        emit(Result.failure(IllegalStateException()))
        emit(Result.success(1))
        probe.subscription.cancel()
        assertEquals(1, removals)
        assertEquals(listOf("error IllegalStateException"), probe.events)
    }

    @Test
    fun deferredFirstRequestGetsCurrentValueAndDemandSaturates() {
        val source = mutableSignalOf(1)
        val probe = Probe<Int>(demand = 0)
        source.asReactiveStreamsPublisher().subscribe(probe)
        source.value = 2
        assertTrue(probe.events.isEmpty())
        probe.subscription.request(1)
        source.value = 3 // No remaining demand.
        probe.subscription.request(Long.MAX_VALUE - 1)
        probe.subscription.request(2)
        source.value = 4
        source.value = 5
        assertEquals(
            listOf("next 2", "returned", "next 4", "returned", "next 5", "returned"),
            probe.events
        )
    }

    @Test
    fun closedSignalCompletesOnceAndNullSignalsFailOnce() {
        val source = mutableSignalOf<Int?>(null)
        val failed = Probe<Int?>()
        source.asReactiveStreamsPublisher().subscribe(failed)
        source.value = 2
        source.close()
        failed.subscription.request(1)
        assertEquals(listOf("error NullPointerException"), failed.events)

        val closed = Probe<Int?>()
        source.asReactiveStreamsPublisher().subscribe(closed)
        closed.subscription.request(0)
        assertEquals(listOf("complete"), closed.events)
    }

    @Test
    fun synchronousValuesAndErrorAreObservedInOrder() {
        val failure = IllegalStateException("terminal")
        val publisher = Publisher<Int> { observer ->
            observer.onSubscribe(object : Subscription {
                override fun request(n: Long) {
                    observer.onNext(1)
                    observer.onNext(1)
                    observer.onNext(2)
                    observer.onError(failure)
                    observer.onNext(3) // Late events are ignored.
                    observer.onComplete()
                }

                override fun cancel() {}
            })
        }
        val signal = publisher.asSignal(initial = 0)
        val seen = mutableListOf<Result<Int>>()
        signal.subscribe { seen.add(it) }
        assertEquals(listOf(0, 1, 2, null), seen.map { it.getOrNull() })
        assertSame(failure, seen.last().exceptionOrNull())
        assertSame(failure, assertFailsWith<IllegalStateException> { signal.value })
        val late = mutableListOf<Result<Int>>()
        signal.subscribe { late.add(it) }
        assertSame(failure, late.single().exceptionOrNull())
    }

    private class FlowRequest : Flow.Subscription {
        val requests = mutableListOf<Long>()
        var cancellations = 0
        override fun request(n: Long) { requests.add(n) }
        override fun cancel() { cancellations++ }
    }

    @Test
    fun failedListenerReplacementReleasesUpstream() {
        val subscription = FlowRequest()
        val publisher = Flow.Publisher<Int> { it.onSubscribe(subscription) }
        val signal = publisher.asJdkPublisher(initial = 0)
        val removeFirst = signal.subscribe {}
        assertFailsWith<IllegalStateException> {
            signal.subscribe {
                removeFirst()
                error("failed initial callback")
            }
        }
        assertEquals(1, subscription.cancellations)
    }

    @Test
    fun jdkFlowRejectsLateAndDuplicateSubscriptions() {
        val observers = mutableListOf<Flow.Subscriber<in Int>>()
        val publisher = Flow.Publisher<Int> { observers.add(it) }
        val signal = publisher.asJdkPublisher(initial = 0, request = 4)
        val unsubscribe = signal.subscribe {}
        unsubscribe()
        val seen = mutableListOf<Int>()
        val remove = signal.subscribe { seen.add(it.getOrThrow()) }
        val old = FlowRequest()
        observers.first().onSubscribe(old)
        val active = FlowRequest()
        observers.last().onSubscribe(active)
        val duplicate = FlowRequest()
        observers.last().onSubscribe(duplicate)
        observers.first().onNext(7)
        observers.first().onError(IllegalStateException("stale"))
        observers.last().onNext(2)
        remove()
        signal.close()
        assertTrue(old.requests.isEmpty())
        assertEquals(1, old.cancellations)
        assertEquals(1, duplicate.cancellations)
        assertEquals(listOf(4L), active.requests)
        assertEquals(1, active.cancellations)
        assertEquals(listOf(0, 2), seen)
    }

    @Test
    fun jdkFlowDeliversSynchronousFailureEvenWithoutInitialValue() {
        val failure = IllegalStateException("failed during request")
        val publisher = Flow.Publisher<Int> { downstream ->
            downstream.onSubscribe(object : Flow.Subscription {
                override fun request(n: Long) = downstream.onError(failure)
                override fun cancel() {}
            })
        }
        val events = mutableListOf<Result<Int>>()
        publisher.asJdkPublisher().subscribe { events.add(it) }
        assertSame(failure, events.single().exceptionOrNull())
    }

    @Test
    fun throwingPublisherRequestCancelsSubscriptionAndDeliversFailure() {
        val failure = IllegalStateException("request threw")
        var cancellations = 0
        val publisher = Publisher<Int> { downstream ->
            downstream.onSubscribe(object : Subscription {
                override fun request(n: Long) { throw failure }
                override fun cancel() { cancellations++ }
            })
        }
        val events = mutableListOf<Result<Int>>()
        val signal = publisher.asSignal()
        signal.subscribe { events.add(it) }
        signal.close()
        assertSame(failure, events.single().exceptionOrNull())
        assertEquals(1, cancellations)
    }

    @Test
    fun jdkFlowKeepsItsConnectionDuringListenerReplacementAndRetainsLastValueOnCompletion() {
        lateinit var source: Flow.Subscriber<in Int>
        val subscription = FlowRequest()
        val publisher = Flow.Publisher<Int> {
            source = it
            it.onSubscribe(subscription)
        }
        val signal = publisher.asJdkPublisher(initial = 0)
        val removeFirst = signal.subscribe {}
        val seen = mutableListOf<Int>()
        signal.subscribe { result ->
            val value = result.getOrThrow()
            seen.add(value)
            if (value == 0) {
                removeFirst()
                source.onNext(1)
            }
        }
        batch {
            source.onNext(2)
            source.onNext(3)
            source.onComplete()
        }
        source.onNext(4)
        assertEquals(listOf(0, 1, 3), seen)
        assertEquals(3, signal.value)
        assertEquals(listOf(Long.MAX_VALUE), subscription.requests)
        assertEquals(0, subscription.cancellations)
    }
}
