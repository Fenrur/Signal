package io.github.fenrur.signal.audit

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.mutableSignalOf
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.onEach
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
