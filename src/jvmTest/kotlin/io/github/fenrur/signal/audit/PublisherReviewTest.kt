package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import java.util.concurrent.Flow
import org.reactivestreams.*
import kotlin.test.*

class PublisherReviewTest {
    private class Input(private val cleanup: Throwable? = null) : Flow.Publisher<Int>, Flow.Subscription {
        var requests = 0
        var cancellations = 0
        override fun subscribe(subscriber: Flow.Subscriber<in Int>) = subscriber.onSubscribe(this)
        override fun request(n: Long) { requests++ }
        override fun cancel() {
            cancellations++
            cleanup?.let { throw it }
        }
    }

    private fun cancellationFailure(throwOnCancel: Boolean) {
        val primary = IllegalArgumentException("initial callback")
        val secondary = IllegalStateException("cleanup")
        val input = Input(secondary.takeIf { throwOnCancel })
        val adapter = input.asJdkPublisher(initial = 1)
        val stop = adapter.subscribe {}
        val observed = assertFails {
            adapter.subscribe {
                stop()
                throw primary
            }
        }
        adapter.close()
        assertEquals(1, input.cancellations)
        assertSame(primary, observed)
    }

    @Test fun initialCallbackFailureIsPrimary() = cancellationFailure(false)
    @Test fun cleanupPreservesTheInitialCallbackFailure() = cancellationFailure(true)

    private fun branch(useDefault: Boolean) {
        val input = Input()
        val fallback = input.asJdkPublisher(initial = 1)
        val main = mutableSignalOf<Int?>(9)
        val display = if (useDefault) main.orElse(fallback)
            else main.isPresent().ifElse(main.orDefault(0), fallback)
        val received = mutableListOf<Int>()
        val cancel = display.subscribe { received += it.getOrThrow() }
        val requestsBefore = input.requests
        main.value = null
        main.value = 7
        val releasesBeforeCancel = input.cancellations
        cancel()
        fallback.close()
        assertEquals(listOf(9, 1, 7), received)
        assertEquals(1, input.requests)
        assertEquals(1, input.cancellations)
        assertEquals(0 to 1, requestsBefore to releasesBeforeCancel)
    }

    @Test fun ifElseSubscribesToTheSelectedBranch() = branch(false)
    @Test fun orElseSubscribesToTheSelectedBranch() = branch(true)

    @Test fun firstRequestInsideRebindingBatchObservesTheReturn() {
        val initial = signalOf(1)
        val primary = bindableSignalOf(initialSignal = initial)
        val secondary = mutableSignalOf(10)
        val view = primary.withLatestFrom(secondary) { a, b -> a + b }
        val events = mutableListOf<Int>()
        lateinit var subscription: Subscription
        view.asReactiveStreamsPublisher().subscribe(object : Subscriber<Int> {
            override fun onSubscribe(s: Subscription) { subscription = s }
            override fun onNext(value: Int) { events.add(value) }
            override fun onComplete() = Unit
            override fun onError(error: Throwable) = throw error
        })
        batch {
            primary.bindTo(signalOf(2))
            subscription.request(2)
            secondary.value = 20
            primary.bindTo(initial)
        }
        subscription.cancel()
        assertEquals(listOf(12, 21), events)
    }
}
