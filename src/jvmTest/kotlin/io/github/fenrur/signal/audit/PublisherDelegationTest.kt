package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription
import kotlin.test.*

class PublisherDelegationTest {
    private class Sink : Subscriber<Int> {
        val events = mutableListOf<Int>()
        val errors = mutableListOf<Throwable>()
        lateinit var handle: Subscription
        override fun onSubscribe(s: Subscription) { handle = s }
        override fun onNext(value: Int) { events.add(value) }
        override fun onError(error: Throwable) { errors.add(error) }
        override fun onComplete() = Unit
    }

    private fun reactiveRoundTrip(delegated: Boolean) {
        val p = mutableSignalOf(1)
        val s = mutableSignalOf(10)
        val sampler = p.withLatestFrom(s) { a, b -> a + b }
        val view = if (delegated) object : Signal<Int> by sampler {} else sampler
        val sink = Sink()
        view.asReactiveStreamsPublisher().subscribe(sink)
        try {
            batch {
                p.value = 2
                sink.handle.request(2)
                s.value = 20
                p.value = 1
            }
            assertEquals(21, view.value)
            assertTrue(sink.errors.isEmpty())
            assertEquals(listOf(12, 21), sink.events)
        } finally { sink.handle.cancel() }
    }

    @Test fun directPublisher() = reactiveRoundTrip(false)
    @Test fun delegatedPublisher() = reactiveRoundTrip(true)
}
