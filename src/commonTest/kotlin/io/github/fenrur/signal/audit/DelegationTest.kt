package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import kotlin.test.*

class DelegationTest {
    private fun roundTripWithLateListener(delegated: Boolean) {
        val p = mutableSignalOf(1)
        val input = if (delegated) object : Signal<Int> by p {} else p
        val pairs = input.pairwise()
        val early = mutableListOf<Pair<Int, Int>>()
        val late = mutableListOf<Pair<Int, Int>>()
        val first = pairs.subscribe { early.add(it.getOrThrow()) }
        val second = batch {
            p.value = 2
            val stop = pairs.subscribe { late.add(it.getOrThrow()) }
            p.value = 1
            stop
        }
        try {
            assertEquals(listOf(1 to 2, 2 to 1), late)
            assertEquals(2 to 1, pairs.value)
            assertEquals(listOf(1 to 1, 2 to 1), early)
        } finally {
            first()
            second()
        }
    }

    @Test fun directPairwise() = roundTripWithLateListener(false)
    @Test fun delegatedPairwise() = roundTripWithLateListener(true)

    private fun accumulatedState(delegated: Boolean) {
        val p = mutableSignalOf(1)
        val input = if (delegated) object : Signal<Int> by p {} else p
        val sum = input.scan(0) { a, b -> a + b }
        val seen = mutableListOf<Int>()
        val stop = sum.subscribe { seen.add(it.getOrThrow()) }
        try {
            batch {
                p.value = 2
                assertEquals(3, sum.value)
                p.value = 1
            }
            assertEquals(4, sum.value)
            assertEquals(listOf(1, 4), seen)
        } finally { stop() }
    }

    @Test fun directScan() = accumulatedState(false)
    @Test fun delegatedScan() = accumulatedState(true)

    private class Row(val id: Int, val label: String) {
        override fun equals(other: Any?) = other is Row && other.id == id
        override fun hashCode() = id
    }

    private fun differentInstances(delegated: Boolean) {
        val proxy = bindableSignalOf(initialValue = Row(1, "old"))
        val input = if (delegated) object : Signal<Row> by proxy {} else proxy
        val label = input.map { it.label }
        val seen = mutableListOf<String>()
        val stop = label.subscribe { seen.add(it.getOrThrow()) }
        try {
            proxy.bindTo(signalOf(Row(1, "new")))
            assertEquals("new", input.value.label)
            assertEquals("new", label.value)
            assertEquals(listOf("old", "new"), seen)
        } finally { stop() }
    }

    @Test fun directProjection() = differentInstances(false)
    @Test fun delegatedProjection() = differentInstances(true)
}
