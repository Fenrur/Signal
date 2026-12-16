package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocalTimeExtensionsTest {
    @Test
    fun componentsAndDateCombinationPreserveNanoseconds() {
        val x = mutableSignalOf(LocalTime.of(1, 2, 3, 4))
        val date = mutableSignalOf(LocalDate.ofEpochDay(0))
        val fixed = x.atDate(date.value)
        val dynamic = x.atDate(date)
        val formatted = x.format(DateTimeFormatter.ISO_LOCAL_TIME)
        assertEquals(1, x.hour().value)
        assertEquals(2, x.minute().value)
        assertEquals(3, x.second().value)
        assertEquals(4, x.nano().value)
        assertEquals(3723, x.toSecondOfDay().value)
        assertEquals(3_723_000_000_004L, x.toNanoOfDay().value)
        assertEquals("01:02:03.000000004", formatted.value)
        assertEquals(fixed.value, dynamic.value)
        date.value = LocalDate.ofEpochDay(1)
        assertEquals(date.value, dynamic.value.toLocalDate())
        x.value = LocalTime.MIDNIGHT
        assertEquals("00:00:00", formatted.value)
        assertEquals(LocalDate.ofEpochDay(0).atStartOfDay(), fixed.value)
        assertEquals(date.value.atStartOfDay(), dynamic.value)
    }

    @Test
    fun shiftsWrapAtMidnightButDifferenceIsSigned() {
        val x = mutableSignalOf(LocalTime.of(23, 59))
        val y = mutableSignalOf(LocalTime.MIDNIGHT)
        val amount = mutableSignalOf(Duration.ofMinutes(1))
        val minutes = mutableSignalOf(1L)
        val later = x + amount
        val earlier = x - amount
        val plus = x.plusMinutes(minutes)
        val minus = x.minusMinutes(minutes)
        val greater = x gt y
        val less = x lt y
        val seen = mutableListOf<Duration>()
        x.durationUntil(y).subscribe { seen.add(it.getOrThrow()) }
        assertTrue(greater.value)
        assertEquals(y.value, later.value)
        assertEquals(y.value, x.plusMinutes(1).value)
        assertEquals(LocalTime.of(23, 58), x.minusMinutes(1).value)
        assertEquals(plus.value, later.value)
        assertEquals(minus.value, earlier.value)
        minutes.value = -1
        amount.value = Duration.ofMinutes(-1)
        assertEquals(y.value, minus.value)
        assertEquals(y.value, earlier.value)
        assertEquals(LocalTime.of(23, 58), plus.value)
        assertEquals(plus.value, later.value)
        x.value = y.value
        y.value = LocalTime.NOON
        assertFalse(greater.value)
        assertTrue(less.value)
        assertEquals(listOf(-1439L, 0L, 720L), seen.map { it.toMinutes() })
    }

    @Test
    fun fixedOffsetsFollowSourceChanges() {
        val initial = LocalTime.MIDNIGHT
        val offset = Duration.ofSeconds(1)
        val x = mutableSignalOf(initial)
        val later = x + offset
        val earlier = x - offset
        assertEquals(initial.plus(offset), later.value)
        assertEquals(initial.minus(offset), earlier.value)
        x.value = later.value
        assertEquals(x.value.plus(offset), later.value)
        assertEquals(x.value.minus(offset), earlier.value)
    }
}
