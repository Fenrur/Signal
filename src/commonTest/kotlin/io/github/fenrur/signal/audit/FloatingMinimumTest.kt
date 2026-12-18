package io.github.fenrur.signal.audit

import io.github.fenrur.signal.mutableSignalOf
import io.github.fenrur.signal.operators.minOfOrNull
import io.github.fenrur.signal.operators.minOrNull
import io.github.fenrur.signal.signalOf
import kotlin.test.Test
import kotlin.test.assertEquals

class FloatingMinimumTest {
    @Test
    fun doubleMinimaMatchKotlinAcrossRevisions() {
        val source = mutableSignalOf(listOf(1.0, Double.NaN))
        val seen = mutableListOf<Result<Double?>>()
        val stop = source.minOrNull().subscribe { seen.add(it) }
        source.value = listOf(1.0)
        source.value = listOf(Double.NaN, 1.0)
        source.value = emptyList()
        stop()
        assertEquals(listOf(Double.NaN, 1.0, Double.NaN, null), seen.map { it.getOrThrow() })
    }

    @Test
    fun bothFloatingTypesPropagateNaNInEitherPositionAndVisitEachItem() {
        for (items in listOf(listOf(1.0, Double.NaN), listOf(Double.NaN, 1.0), listOf(0.0, -0.0), emptyList())) {
            val floats = items.map { it.toFloat() }
            assertEquals(items.minOrNull(), signalOf(items).minOrNull().value)
            assertEquals(floats.minOrNull(), signalOf(floats).minOrNull().value)
            assertEquals(floats.minOfOrNull { it }, signalOf(floats).minOfOrNull { it }.value)
            var visits = 0
            val selected = signalOf(items).minOfOrNull { visits++; it }
            assertEquals(items.minOfOrNull { it }, selected.value)
            assertEquals(items.size, visits)
        }
    }
}
