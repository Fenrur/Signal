package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import io.github.fenrur.signal.impl.CopyOnWriteArrayList
import kotlin.test.*

class NotificationProbeTest {
    @Test fun flatMapStillPushesFromItsSelectedSourceAfterConcurrentSwitching() {
        val sources = List(4) { mutableSignalOf(it) }
        val selector = mutableSignalOf(0)
        val flattened = selector.flatMap { sources[it] }
        val events = CopyOnWriteArrayList<Result<Int>>()
        val stop = flattened.subscribe { events.add(it) }
        try {
            runConcurrently(4) { worker ->
                repeat(100) {
                    selector.value = (worker + it) % sources.size
                    sources[worker].update { old -> old + 4 }
                }
            }
            val index = selector.value
            assertEquals(sources[index].value, events.last().getOrThrow())
            val before = events.size
            for (i in sources.indices) if (i != index) sources[i].value = -1
            assertEquals(before, events.size)
            sources[index].value = 9999
            assertEquals(before + 1, events.size)
            assertEquals(9999, events.last().getOrThrow())
            assertTrue(events.all { it.isSuccess })
        } finally { stop(); flattened.close() }
    }

    private data class Total(val last: Int = 0, val sum: Int = 0)
    @Test fun scanPushesTheLastRevisionAndContinuesAfterConcurrentIncrements() {
        val source = mutableSignalOf(0)
        val scan = source.scan(Total()) { prev, next -> Total(next, prev.sum + next) }
        val events = CopyOnWriteArrayList<Result<Total>>()
        val stop = scan.subscribe { events.add(it) }
        try {
            runConcurrently(4) { repeat(100) { source.update { it + 1 } } }
            assertEquals(400, source.value)
            val last = events.last().getOrThrow()
            assertEquals(400, last.last)
            assertTrue(last.sum in 400..80200)
            val observed = events.map { it.getOrThrow() }
            assertTrue(observed.zipWithNext().all { (a, b) ->
                b.last > a.last && b.sum >= a.sum + b.last
            })
            source.value = 401
            assertEquals(Total(401, last.sum + 401), events.last().getOrThrow())
        } finally { stop(); scan.close() }
    }

    @Test fun longChainPushesAfterWorkersFinishWithoutSleepingOrReadingChain() {
        val source = mutableSignalOf(0)
        var chain: Signal<Int> = source
        repeat(50) { chain = chain.map { it + 1 } }
        val events = CopyOnWriteArrayList<Result<Int>>()
        val stop = chain.subscribe { events.add(it) }
        try {
            runConcurrently(4) { repeat(25) { source.update { it + 1 } } }
            assertEquals(100, source.value)
            assertEquals(150, events.last().getOrThrow())
            source.value = 101
            assertEquals(151, events.last().getOrThrow())
            assertTrue(events.map { it.getOrThrow() }.zipWithNext().all { (a, b) -> a < b })
        } finally { stop(); chain.close() }
    }
}
