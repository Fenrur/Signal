package io.github.fenrur.signal.audit

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.bindableMutableSignalOf
import io.github.fenrur.signal.bindableSignalOf
import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.mutableSignalOf
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.onEach
import io.github.fenrur.signal.operators.withLatestFrom
import io.github.fenrur.signal.signalOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DepthTest {
    @Test fun deepMapsReadSubscribePublishAndRelease() {
        val source = mutableSignalOf(0)
        var tail: Signal<Int> = source
        repeat(5_000) { tail = tail.map { it + 1 } }
        assertEquals(5_000, tail.value)
        val seen = mutableListOf<Int>()
        val cancel = tail.subscribe { seen.add(it.getOrThrow()) }
        source.value = 1
        cancel()
        source.value = 2
        assertEquals(listOf(5_000, 5_001), seen)
        assertEquals(5_003, tail.map { it + 1 }.value)
    }

    @Test fun deepMixedChainRunsEachCommittedActionOnce() {
        val source = mutableSignalOf(0)
        var tail: Signal<Int> = source
        var calls = 0
        repeat(1_000) {
            tail = tail.map { it + 1 }.onEach { calls++ }
        }
        assertEquals(1_000, calls)
        val seen = mutableListOf<Int>()
        val cancel = tail.subscribe { seen.add(it.getOrThrow()) }
        source.value = 1
        cancel()
        source.value = 2
        assertEquals(listOf(1_000, 1_001), seen)
        assertEquals(2_000, calls)
        assertEquals(1_002, tail.value)
        assertEquals(3_000, calls)
    }

    private fun deepSubscriptions(depth: Int, increment: Int, append: (Signal<Int>) -> Signal<Int>) {
        val source = DefaultMutableSignal(0)
        var tail: Signal<Int> = source
        repeat(depth) { tail = append(tail) }
        val events = mutableListOf<Int>()
        val cancel = tail.subscribe { events.add(it.getOrThrow()) }
        source.value = 1
        cancel()
        assertFalse(source.hasObservers)
        source.value = 2
        assertEquals(listOf(increment, increment + 1), events)
        assertEquals(increment + 2, tail.value)
    }

    @Test fun deepProxiesConnectPublishAndRelease() = deepSubscriptions(5_000, 0) {
        bindableSignalOf(initialSignal = it)
    }

    @Test fun deepSamplersConnectPublishAndRelease() = deepSubscriptions(1_500, 1_500) {
        it.withLatestFrom(signalOf(1)) { a, b -> a + b }
    }

    @Test fun deepOwnedProxiesForwardMutableOperationsAndClose() {
        val source = DefaultMutableSignal(0)
        var tail: MutableSignal<Int> = source
        repeat(20_000) {
            tail = bindableMutableSignalOf(initialSignal = tail, takeOwnership = true)
        }
        val events = mutableListOf<Int>()
        val cancel = tail.subscribe { events.add(it.getOrThrow()) }
        tail.value = 1
        tail.update { it + 1 }
        tail.close()
        cancel()
        assertEquals(listOf(0, 1, 2), events)
        assertEquals(2, source.value)
        assertTrue(source.isClosed)
        assertFalse(source.hasObservers)
    }
}
