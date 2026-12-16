package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.flatten
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.withLatestFrom
import java.util.concurrent.Flow
import org.reactivestreams.*
import kotlin.test.*

class PublisherBoundaryTest {
    private class Input<T : Any> : Flow.Publisher<T>, Publisher<T>, Flow.Subscription, Subscription {
        lateinit var emit: (T) -> Unit
        lateinit var complete: () -> Unit
        var cancellations = 0

        override fun subscribe(subscriber: Flow.Subscriber<in T>) {
            emit = subscriber::onNext
            complete = subscriber::onComplete
            subscriber.onSubscribe(this)
        }

        override fun subscribe(subscriber: Subscriber<in T>) {
            emit = subscriber::onNext
            complete = subscriber::onComplete
            subscriber.onSubscribe(this)
        }

        override fun cancel() { cancellations++ }
        override fun request(n: Long) = Unit
    }

    private class Probe<T>(val receive: (T, Subscription) -> Unit = { _, _ -> }) : Subscriber<T> {
        lateinit var subscription: Subscription
        val items = mutableListOf<T>()
        val errors = mutableListOf<Throwable>()
        var completions = 0

        override fun onSubscribe(s: Subscription) { subscription = s }
        override fun onNext(item: T) {
            items.add(item)
            receive(item, subscription)
        }
        override fun onError(error: Throwable) { errors.add(error) }
        override fun onComplete() { completions++ }
    }

    private fun firstRequest(jdk: Boolean, wait: Boolean) {
        val input = Input<Int>()
        val signal = if (jdk) input.asJdkPublisher() else input.asSignal()
        val probe = Probe<Int>()
        signal.asReactiveStreamsPublisher().subscribe(probe)
        if (wait) probe.subscription.request(2)
        batch {
            input.emit(1)
            assertEquals(1, signal.value)
            if (!wait) probe.subscription.request(2)
            input.emit(2)
        }
        input.emit(3)
        assertEquals(if (wait) listOf(2, 3) else listOf(1, 2), probe.items)
        assertTrue(probe.errors.isEmpty())
        probe.subscription.cancel()
        assertEquals(1, input.cancellations)
    }

    @Test fun firstJdkRequestSamplesBeforeTheFirstCallback() = firstRequest(true, false)
    @Test fun firstReactiveRequestSamplesBeforeTheFirstCallback() = firstRequest(false, false)
    @Test fun waitingForTheFirstItemPreservesDemand() {
        firstRequest(true, true)
        firstRequest(false, true)
    }

    @Test fun onlyTheSubscriberWithAnIntermediateRequestSeesTheReturn() {
        val primary = mutableSignalOf(1)
        val secondary = mutableSignalOf(10)
        val signal = primary.withLatestFrom(secondary) { x, y -> x + y }.map { it }
        val publisher = signal.asReactiveStreamsPublisher()
        val early = Probe<Int>()
        val late = Probe<Int>()
        publisher.subscribe(early)
        publisher.subscribe(late)
        early.subscription.request(3)
        batch {
            primary.value = 2
            late.subscription.request(3)
            secondary.value = 20
            primary.value = 1
        }
        primary.value = 3
        assertEquals(listOf(11, 23), early.items)
        assertEquals(listOf(12, 21, 23), late.items)
        early.subscription.cancel()
        late.subscription.cancel()
    }

    private fun delegated(jdk: Boolean, empty: Boolean) {
        val input = Input<Int>()
        val adapter = if (jdk) input.asJdkPublisher() else input.asSignal()
        val facade = object : Signal<Int> by adapter {}
        val events = mutableListOf<Result<Int>>()
        val stop = signalOf<Signal<Int>>(facade).flatten().subscribe { events.add(it) }
        assertIs<IllegalStateException>(events.single().exceptionOrNull())
        if (!empty) input.emit(42)
        input.complete()
        stop()
        assertEquals(2, events.size)
        if (empty) assertIs<NoSuchElementException>(events.last().exceptionOrNull())
        else assertEquals(42, events.last().getOrThrow())
    }

    @Test fun delegatedJdkReceivesDeferredValueOrEmptyCompletion() {
        delegated(true, false)
        delegated(true, true)
    }

    @Test fun delegatedReactiveReceivesDeferredValueOrEmptyCompletion() {
        delegated(false, false)
        delegated(false, true)
    }

    private fun queuedTerminal(projected: Boolean, cancel: Boolean) {
        val raw = mutableSignalOf<Int?>(0)
        val signal = if (projected) raw.map { checkNotNull(it) } else raw
        val sink = Probe<Int?> { item, subscription ->
            if (item == 0) {
                raw.value = 1
                raw.value = 2
                raw.value = null
                if (cancel) subscription.cancel()
            }
        }
        signal.asReactiveStreamsPublisher().subscribe(sink)
        sink.subscription.request(3)
        assertEquals(if (cancel) listOf(0) else listOf(0, 1, 2), sink.items.toList())
        assertEquals(0, sink.completions)
        if (cancel) assertTrue(sink.errors.isEmpty())
        else if (projected) assertIs<IllegalStateException>(sink.errors.single())
        else assertIs<NullPointerException>(sink.errors.single())
    }

    @Test fun cancelDiscardsItemsAndAPendingNullOrProjectionFailure() {
        queuedTerminal(false, true)
        queuedTerminal(true, true)
    }

    @Test fun withoutCancellationReservedItemsDrainBeforeTheFailure() {
        queuedTerminal(false, false)
        queuedTerminal(true, false)
    }

    private class Token(val id: Int) {
        var beforeComparison: () -> Unit = {}
        override fun equals(other: Any?): Boolean {
            beforeComparison()
            return other is Token && other.id == id
        }
        override fun hashCode() = id
    }

    private fun closeInComparison(jdk: Boolean) {
        val input = Input<Token>()
        val seed = Token(1)
        val signal = if (jdk) input.asJdkPublisher(initial = seed) else input.asSignal(initial = seed)
        val seen = mutableListOf<Int>()
        signal.subscribe { seen.add(it.getOrThrow().id) }
        seed.beforeComparison = { signal.close() }
        input.emit(Token(2))
        assertTrue(signal.isClosed)
        assertEquals(1, input.cancellations)
        assertSame(seed, signal.value)
        assertEquals(listOf(1), seen)
    }

    @Test fun jdkCloseFromEqualsFreezesThePreviousState() = closeInComparison(true)
    @Test fun reactiveCloseFromEqualsFreezesThePreviousState() = closeInComparison(false)
}
