package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.map
import org.reactivestreams.*
import kotlin.test.*

class InteropAuditTest {
    private class Probe(private val start: (Subscription) -> Unit) : Subscriber<Int> {
        val events = mutableListOf<String>()
        override fun onSubscribe(s: Subscription) = start(s)
        override fun onNext(x: Int) { events.add("next $x") }
        override fun onError(t: Throwable) { events.add("error") }
        override fun onComplete() { events.add("complete") }
    }

    @Test
    fun demandMustNotOverflow() {
        val probe = Probe { it.request(Long.MAX_VALUE); it.request(1) }
        val x = mutableSignalOf(1)
        x.asReactiveStreamsPublisher().subscribe(probe)
        x.value = 2
        assertEquals(listOf("next 1", "next 2"), probe.events)
    }

    @Test
    fun noNextAfterInvalidDemand() {
        val probe = Probe { it.request(1); it.request(0) }
        val x = mutableSignalOf(1)
        x.asReactiveStreamsPublisher().subscribe(probe)
        assertEquals(listOf("error"), probe.events)
    }

    @Test
    fun cancellingOnSubscribeDetachesUpstream() {
        var calls = 0
        val x = mutableSignalOf(0)
        val mapped = x.map { calls++; it }
        mapped.asReactiveStreamsPublisher().subscribe(Probe { it.cancel() })
        val before = calls
        x.value = 1
        assertEquals(before, calls)
    }

    @Test
    fun synchronousPublisherErrorIsDelivered() {
        val publisher = Publisher<Int> { downstream ->
            downstream.onSubscribe(object : Subscription {
                override fun request(n: Long) { downstream.onError(IllegalStateException("failed")) }
                override fun cancel() {}
            })
        }
        val events = mutableListOf<String>()
        val x = publisher.asSignal()
        x.subscribe { events.add(it.fold({ it.toString() }, { "error" })) }
        assertEquals(listOf("error"), events)
    }

    @Test
    fun bindingAMappedCycleIsRejected() {
        val x = bindableSignalOf(initialValue = 1)
        val next = x.map { it + 1 }
        val previous = x.currentSignal()
        assertFailsWith<IllegalStateException> { x.bindTo(next) }
        assertSame(previous, x.currentSignal())
        assertEquals(1, x.value)
    }
}
