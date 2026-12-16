package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.Period
import java.time.format.DateTimeFormatter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocalDateExtensionsTest {
    @Test
    fun leapDayComponentsAndFormatting() {
        val x = mutableSignalOf(LocalDate.of(2024, 2, 29))
        val leap = x.isLeapYear()
        val days = x.lengthOfMonth()
        val formatted = x.format(DateTimeFormatter.BASIC_ISO_DATE)
        val epochDay = x.toEpochDay()
        assertTrue(leap.value)
        assertEquals(29, days.value)
        assertEquals(2024, x.year().value)
        assertEquals(Month.FEBRUARY, x.month().value)
        assertEquals(2, x.monthValue().value)
        assertEquals(29, x.dayOfMonth().value)
        assertEquals(DayOfWeek.THURSDAY, x.dayOfWeek().value)
        assertEquals(60, x.dayOfYear().value)
        assertEquals("20240229", formatted.value)
        x.value = LocalDate.ofEpochDay(0)
        assertFalse(leap.value)
        assertEquals(31, days.value)
        assertEquals(0L, epochDay.value)
        assertEquals("19700101", formatted.value)
    }

    @Test
    fun periodAndDayShiftsRespectMonthBoundaries() {
        val x = mutableSignalOf(LocalDate.of(2024, 1, 31))
        val y = mutableSignalOf(LocalDate.of(2024, 2, 1))
        val amount = mutableSignalOf(Period.ofMonths(1))
        val offset = mutableSignalOf(1L)
        val later = x + amount
        val earlier = x - amount
        val plus = x.plusDays(offset)
        val minus = x.minusDays(offset)
        val distance = x.daysUntil(y)
        val greater = x gt y
        val less = x lt y
        val seen = mutableListOf<Long>()
        distance.subscribe { seen.add(it.getOrThrow()) }
        assertEquals(LocalDate.of(2024, 2, 29), later.value)
        assertEquals(LocalDate.of(2023, 12, 31), earlier.value)
        assertEquals(y.value, x.plusDays(1).value)
        assertEquals(LocalDate.of(2024, 1, 30), x.minusDays(1).value)
        assertTrue(less.value)
        assertEquals(y.value, plus.value)
        offset.value = -1
        assertEquals(y.value, minus.value)
        assertEquals(LocalDate.of(2024, 1, 30), plus.value)
        amount.value = Period.ZERO
        assertEquals(x.value, later.value)
        assertEquals(x.value, earlier.value)
        y.value = x.value
        x.value = LocalDate.of(2024, 2, 2)
        assertTrue(greater.value)
        assertFalse(less.value)
        assertEquals(listOf(1L, 0L, -2L), seen)
    }

    @Test
    fun combiningDateAndTimeFollowsBothParts() {
        val date = mutableSignalOf(LocalDate.of(2024, 2, 29))
        val time = mutableSignalOf(LocalTime.NOON)
        val dynamic = date.atTime(time)
        val fixed = date.atTime(LocalTime.NOON)
        val midnight = date.atStartOfDay()
        assertEquals(fixed.value, dynamic.value)
        time.value = LocalTime.MIDNIGHT
        assertEquals(midnight.value, dynamic.value)
        date.value = LocalDate.of(2025, 1, 1)
        assertEquals(date.value, fixed.value.toLocalDate())
        assertEquals(date.value.atStartOfDay(), dynamic.value)
    }

    @Test
    fun fixedOffsetsFollowSourceChanges() {
        val initial = LocalDate.of(2024, 2, 29)
        val offset = Period.ofYears(1)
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
