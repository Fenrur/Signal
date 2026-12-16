package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class SequenceExtensionsTest {

    @Test
    fun `intermediate operations preserve laziness and support infinite sequences`() {
        var visits = 0
        val x = mutableSignalOf(generateSequence(0) { it + 1 })
        val query = x.drop(1).filterElements { it % 2 == 0 }.mapElements { visits++; it * 2 }.take(3)
        assertEquals(0, visits)
        val values = query.toList()
        assertEquals(listOf(4, 8, 12), values.value)
        assertEquals(3, visits)
        x.value = sequenceOf(1, 2, 3)
        assertEquals(listOf(4), values.value)
    }

    @Test
    fun `terminal operations handle duplicate and empty inputs`() {
        val x = mutableSignalOf(sequenceOf(1, 1, 2))
        val first = x.firstOrNull()
        val last = x.lastOrNull()
        val count = x.distinct().count()
        val set = x.toSet()
        val sum = x.fold(0) { a, b -> a + b }
        val flags = listOf(x.any { it == 2 }, x.all { it > 0 }, x.none { it == 1 })
        assertEquals(listOf(true, true, false), flags.map { it.value })
        assertEquals(1, first.value)
        assertEquals(2, last.value)
        assertEquals(2, count.value)
        assertEquals(4, sum.value)
        assertEquals(setOf(1, 2), set.value)
        x.value = emptySequence()
        assertEquals(listOf(false, true, true), flags.map { it.value })
        assertNull(first.value)
        assertNull(last.value)
        assertTrue(set.value.isEmpty())
        assertEquals(0, sum.value)
    }

    @Test
    fun `orEmpty switches between missing and present values`() {
        val source = mutableSignalOf<Sequence<Int>?>(null)
        val current = source.orEmpty()
        assertTrue(current.value.none())
        val data = sequenceOf(2)
        source.value = data
        assertEquals(data.toList(), current.value.toList())
        source.value = null
        assertTrue(current.value.none())
    }
}
