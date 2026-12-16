package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.impl.FlowSignal
import io.github.fenrur.signal.impl.ReactiveStreamsSignal
import java.util.concurrent.Flow
import org.reactivestreams.Publisher
import kotlin.test.*

class AdapterTest {
    private val jdk = Flow.Publisher<String> { }
    private val rs = Publisher<String> { }

    @Suppress("DEPRECATION")
    @Test fun jdkMustPreserveNonNullInitial() {
        assertFailsWith<IllegalArgumentException> { FlowSignal<String>(jdk, null, true) }
    }

    @Suppress("DEPRECATION")
    @Test fun reactiveMustPreserveNonNullInitial() {
        assertFailsWith<IllegalArgumentException> { ReactiveStreamsSignal<String>(rs, null, true) }
    }

    @Test fun controlExplicitInitial() {
        assertEquals("ready", FlowSignal.withInitial(jdk, "ready").value)
        assertEquals("ready", ReactiveStreamsSignal.withInitial(rs, "ready").value)
    }

    @Test fun explicitNullIsAPresentValue() {
        val flow = Flow.Publisher<String?> {}.asJdkPublisher(initial = null)
        val reactive = Publisher<String?> {}.asSignal(initial = null)
        for (signal in listOf<Signal<String?>>(flow, reactive)) {
            val seen = mutableListOf<String?>()
            signal.subscribe { seen.add(it.getOrThrow()) }
            assertNull(signal.value)
            assertEquals(listOf<String?>(null), seen)
            signal.close()
        }
    }

    @Test fun emptyPublisherFailsCurrentAndFutureObservers() {
        var subscriptions = 0
        val source = Flow.Publisher<Int> { listener ->
            subscriptions++
            listener.onSubscribe(object : Flow.Subscription {
                override fun request(n: Long) = listener.onComplete()
                override fun cancel() = Unit
            })
        }.asJdkPublisher()
        repeat(2) {
            val seen = mutableListOf<Result<Int>>()
            val stop = source.subscribe { seen.add(it) }
            val failure = assertIs<NoSuchElementException>(seen.single().exceptionOrNull())
            assertSame(failure, assertFailsWith<NoSuchElementException> { source.value })
            stop()
        }
        assertEquals(1, subscriptions)
    }

    @Test fun immediateOperatorsRequireAnInitialItem() {
        var subscriptions = 0
        val source = Flow.Publisher<Int> { listener ->
            subscriptions++
            listener.onSubscribe(object : Flow.Subscription {
                override fun request(n: Long) { listener.onNext(7) }
                override fun cancel() = Unit
            })
        }.asJdkPublisher()
        assertFailsWith<IllegalStateException> { source.map { it + 1 } }
        assertEquals(0, subscriptions)
        val direct = mutableListOf<Int>()
        source.subscribe { direct.add(it.getOrThrow()) }
        val after = source.map { it + 1 }.value
        assertEquals(listOf(7), direct)
        assertEquals(8, after)
    }
}
