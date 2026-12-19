package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import kotlin.test.Test
import kotlin.test.assertEquals

class SamplingIdentityTest {
    private fun compare(project: (Signal<Int>) -> Signal<Int>) {
        val x = mutableSignalOf(1)
        val y = mutableSignalOf(10)
        val sum = x.withLatestFrom(y, Int::plus)
        val same = project(sum)
        val direct = mutableListOf<Int>()
        val projected = mutableListOf<Int>()
        val first = sum.subscribe {}
        val keep = same.subscribe {}
        y.value = 20
        val second = sum.subscribe { direct += it.getOrThrow() }
        val late = same.subscribe { projected += it.getOrThrow() }
        x.value = -9
        listOf(first, keep, second, late).forEach { it() }
        assertEquals(11, sum.value)
        assertEquals(11, same.value)
        assertEquals(listOf(21, 11), direct)
        assertEquals(direct, projected)
    }

    @Test fun addingAConstantZeroPreservesNotifications() = compare { it + 0 }

    @Test fun samplingAConstantZeroPreservesNotifications() =
        compare { it.withLatestFrom(signalOf(0), Int::plus) }
}
