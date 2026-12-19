package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription
import kotlin.test.*

class DownstreamTest {
    private class Sink : Subscriber<Int> {
        lateinit var handle: Subscription
        val seen = mutableListOf<Int>()
        val errors = mutableListOf<Throwable>()
        override fun onSubscribe(s: Subscription) { handle = s }
        override fun onNext(x: Int) { seen.add(x) }
        override fun onError(error: Throwable) { errors.add(error) }
        override fun onComplete() = Unit
    }

    private fun childError(update: Boolean) {
        val raw = mutableSignalOf("2")
        val parent = raw.bimap(String::toInt, Int::toString)
        val sibling = parent.map { it * 5 }
        val child = parent.bimap({ it }, { next -> require(next >= 0) { "negative quantity" }; next })
        val sink = Sink()
        sibling.asReactiveStreamsPublisher().subscribe(sink)
        try {
            sink.handle.request(2)
            assertFailsWith<IllegalArgumentException> {
                if (update) child.update { -1 } else child.value = -1
            }
            assertEquals("2", raw.value)
            raw.value = "3"
            assertEquals(15, sibling.value)
            assertEquals(listOf(10, 15), sink.seen, "Sibling terminated with ${sink.errors}")
            assertTrue(sink.errors.isEmpty())
        } finally { sink.handle.cancel() }
    }

    @Test fun directAssignmentKeepsPublisherAlive() = childError(false)
    @Test fun atomicUpdateKeepsPublisherAlive() = childError(true)

    private fun firstRequest(rebind: Boolean) {
        val original = mutableSignalOf(1)
        val primary = bindableSignalOf(initialSignal = original)
        val secondary = mutableSignalOf(10)
        val value = primary.withLatestFrom(secondary) { x, y -> x + y }
        val sink = Sink()
        value.asReactiveStreamsPublisher().subscribe(sink)
        try {
            batch {
                if (rebind) primary.bindTo(signalOf(2)) else original.value = 2
                sink.handle.request(2)
                secondary.value = 20
                if (rebind) primary.bindTo(original) else original.value = 1
            }
            assertTrue(sink.errors.isEmpty())
            assertEquals(21, value.value)
            assertEquals(listOf(12, 21), sink.seen)
        } finally { sink.handle.cancel() }
    }

    @Test fun batchWithSourceWrites() = firstRequest(false)
    @Test fun batchWithSourceReplacement() = firstRequest(true)

    @Test fun suppressedSecondaryFailureDoesNotTerminateThePublisher() {
        val raw = mutableSignalOf(1)
        val delta = mutableSignalOf(10)
        val offset = mutableSignalOf(100)
        val inner = raw.withLatestFrom(delta, Int::plus)
        val secondary = offset.map { check(it >= 0) { "unavailable" }; it }
        val outer = inner.withLatestFrom(secondary, Int::plus)
        val sink = Sink()
        outer.asReactiveStreamsPublisher().subscribe(sink)
        try {
            sink.handle.request(2)
            offset.value = -1
            delta.value = 9
            raw.value = 2 // The inner primary still produces 11.
            assertTrue(sink.errors.isEmpty())
            offset.value = 200
            raw.value = 1
            assertEquals(listOf(111, 210), sink.seen)
            offset.value = -1
            raw.value = 3 // A real primary change must expose the failure.
            assertIs<IllegalStateException>(sink.errors.single())
        } finally { sink.handle.cancel() }
    }
}
