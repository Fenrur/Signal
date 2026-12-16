package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.time.Period
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PeriodExtensionsTest {
    @Test
    fun calendarArithmeticKeepsDaysSeparateFromMonths() {
        val x = mutableSignalOf(Period.of(1, 14, 3))
        val y = mutableSignalOf(Period.ofMonths(2))
        val factor = mutableSignalOf(2)
        val sum = x + y
        val difference = x - y
        val opposite = -x
        val scaled = x * factor
        val normalized = x.normalized()
        val totalMonths = x.toTotalMonths()
        val negative = x.isNegative()
        val zero = x.isZero()
        val seen = mutableListOf<Period>()
        normalized.subscribe { seen.add(it.getOrThrow()) }
        assertEquals(1, x.years().value)
        assertEquals(14, x.months().value)
        assertEquals(3, x.days().value)
        assertEquals(26L, totalMonths.value)
        assertEquals(Period.of(1, 16, 3), sum.value)
        assertEquals(Period.of(1, 12, 3), difference.value)
        assertEquals(Period.of(-1, -14, -3), opposite.value)
        assertEquals(Period.of(2, 28, 6), scaled.value)
        factor.value = 0
        assertEquals(Period.ZERO, scaled.value)
        x.value = Period.ZERO
        assertTrue(zero.value)
        x.value = Period.ofDays(-1)
        assertFalse(zero.value)
        assertTrue(negative.value)
        assertEquals(0L, totalMonths.value)
        y.value = Period.ofDays(1)
        assertEquals(Period.ZERO, sum.value)
        assertEquals(Period.ofDays(-2), difference.value)
        assertEquals(listOf(Period.of(2, 2, 3), Period.ZERO, Period.ofDays(-1)), seen)
    }

    @Test
    fun fixedOffsetsFollowSourceChanges() {
        val initial = Period.ofMonths(14)
        val offset = Period.ofMonths(2)
        val x = mutableSignalOf(initial)
        val later = x + offset
        val earlier = x - offset
        assertEquals(initial.plus(offset), later.value)
        assertEquals(initial.minus(offset), earlier.value)
        x.value = later.value
        assertEquals(x.value.plus(offset), later.value)
        assertEquals(x.value.minus(offset), earlier.value)
        assertEquals(x.value.multipliedBy(2), (x * 2).value)
    }
}
