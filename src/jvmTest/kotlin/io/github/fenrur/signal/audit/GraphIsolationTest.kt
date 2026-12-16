package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.flatten
import io.github.fenrur.signal.operators.withLatestFrom
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import kotlin.test.*

class GraphIsolationTest {
    private fun isolate(throwInBatch: Boolean) {
        val businessError = IllegalStateException("business operation")
        val refusal = IllegalArgumentException("subscription")
        val rejected = object : Signal<Int> by signalOf(5) {
            override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber = throw refusal
        }
        val unrelated = mutableSignalOf(0)
        val selector = mutableSignalOf<Signal<Int>>(signalOf(4))
        val sampler = selector.flatten().withLatestFrom(signalOf(1)) { a, b -> a + b }
        val events = mutableListOf<Result<Int>>()
        val stop = sampler.subscribe { events.add(it) }
        try {
            val writer = FutureTask<Unit> { selector.value = rejected }
            val error = runCatching {
                batch {
                    unrelated.value = 1
                    Thread(writer).apply { isDaemon = true }.start()
                    writer.get(5, TimeUnit.SECONDS)
                    if (throwInBatch) throw businessError
                }
            }.exceptionOrNull()
            assertSame(if (throwInBatch) businessError else null, error)
            assertTrue(businessError.suppressedExceptions.isEmpty())
            assertSame(rejected, selector.value)
            selector.value = signalOf(4)
            selector.value = signalOf(7)
            assertEquals(
                listOf(Result.success(5), Result.failure(refusal), Result.success(5), Result.success(8)),
                events
            )
        } finally {
            stop()
        }
    }

    @Test fun anotherThreadsSubscriptionErrorStaysOnItsGraph() = isolate(false)
    @Test fun anotherThreadsSubscriptionErrorPreservesTheBatchFailure() = isolate(true)

    private class Model(val id: Int) {
        var fail = false
        override fun equals(other: Any?): Boolean {
            check(!fail) { "equality failed" }
            return other is Model && id == other.id
        }
        override fun hashCode() = id
    }

    @Test fun failedPrimaryComparisonCannotEscapeOrSuppressTheNewValue() {
        val first = Model(1)
        val primary = bindableSignalOf(initialValue = first)
        val sampler = primary.withLatestFrom(signalOf(10)) { model, b -> model.id + b }
        val events = mutableListOf<Result<Int>>()
        val stop = sampler.subscribe { events.add(it) }
        try {
            first.fail = true
            val writer = FutureTask<Unit> { primary.bindTo(signalOf(Model(2))) }
            batch {
                Thread(writer).apply { isDaemon = true }.start()
                writer.get(5, TimeUnit.SECONDS)
            }
            primary.bindTo(signalOf(Model(3)))
            assertEquals(listOf(11, 12, 13), events.map { it.getOrThrow() })
        } finally {
            stop()
        }
    }
}
