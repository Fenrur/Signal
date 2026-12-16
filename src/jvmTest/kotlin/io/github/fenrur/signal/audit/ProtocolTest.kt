package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription
import kotlin.test.*

class ProtocolTest {
    private class Source(val throws: Boolean, val signal: MutableSignal<Int> = mutableSignalOf(1)) : Signal<Int> by signal {
        var detachments = 0
        override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
            val stop = signal.subscribe(listener)
            return {
                stop()
                detachments++
                if (throws) error("cleanup")
            }
        }
    }

    private class Sink(
        val requestImmediately: Boolean = false,
        val afterNext: (Subscription) -> Unit = {}
    ) : Subscriber<Int> {
        lateinit var handle: Subscription
        val errors = mutableListOf<Throwable>()
        val seen = mutableListOf<Int>()
        override fun onSubscribe(s: Subscription) {
            handle = s
            if (requestImmediately) s.request(Long.MAX_VALUE)
        }
        override fun onNext(x: Int) {
            seen.add(x)
            afterNext(handle)
        }
        override fun onError(error: Throwable) { errors.add(error) }
        override fun onComplete() = Unit
    }

    private fun probe(cancel: Boolean, throwing: Boolean) {
        val source = Source(throwing)
        val sink = Sink()
        source.asReactiveStreamsPublisher().subscribe(sink)
        val result = runCatching { if (cancel) sink.handle.cancel() else sink.handle.request(0) }
        sink.handle.cancel()
        sink.handle.request(2)
        source.signal.value = 2
        assertTrue(sink.seen.isEmpty())
        assertEquals(1, source.detachments)
        assertTrue(result.isSuccess, "Subscription methods must return normally")
        if (cancel) assertTrue(sink.errors.isEmpty()) else assertIs<IllegalArgumentException>(sink.errors.single())
    }
    @Test fun cancelMustNotLetCleanupEscape() = probe(true, true)
    @Test fun invalidDemandMustSignalTheError() = probe(false, true)
    @Test fun controlNormalCleanup() { probe(true, false); probe(false, false) }

    @Test fun reentrantCancellationDoesNotLeakCleanupFailure() {
        val source = Source(true)
        val sink = Sink(requestImmediately = true) { it.cancel() }
        source.asReactiveStreamsPublisher().subscribe(sink)
        source.signal.value = 2
        assertEquals(listOf(1), sink.seen)
        assertTrue(sink.errors.isEmpty())
        assertEquals(1, source.detachments)
    }

    @Test fun slowSubscriberRetainsBoundedOrderedPrefixAndLatestItem() {
        // The first deferred request drains outside the source callback.
        // Keep it busy while the signal supplies many more revisions.
        val source = mutableSignalOf(0)
        var first = true
        val sink = Sink {
            if (first) {
                first = false
                for (i in 1..10_000) source.value = i
            }
        }
        source.asReactiveStreamsPublisher().subscribe(sink)
        sink.handle.request(Long.MAX_VALUE)
        assertEquals((0..255).toList() + 10_000, sink.seen)
        source.value = 10_001
        assertEquals(10_001, sink.seen.last())
        sink.handle.cancel()
    }
}
