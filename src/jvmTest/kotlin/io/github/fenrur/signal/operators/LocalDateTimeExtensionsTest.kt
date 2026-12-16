package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Period
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocalDateTimeExtensionsTest {
    @Test
    fun calendarAndClockShiftsCrossDateBoundaries() {
        val x = mutableSignalOf(LocalDateTime.of(2024, 2, 29, 23, 30))
        val y = mutableSignalOf(LocalDateTime.of(2024, 3, 1, 0, 0))
        val hour = mutableSignalOf(Duration.ofHours(1))
        val year = mutableSignalOf(Period.ofYears(1))
        val next = x + hour
        val last = x - year
        val greater = x gt y
        val less = x lt y
        val seen = mutableListOf<Duration>()
        x.durationUntil(y).subscribe { seen.add(it.getOrThrow()) }
        assertEquals(LocalDate.of(2024, 3, 1), next.toLocalDate().value)
        assertEquals(LocalTime.of(0, 30), next.toLocalTime().value)
        assertEquals("2023-02-28T23:30:00", last.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME).value)
        assertTrue(less.value)
        hour.value = Duration.ZERO
        year.value = Period.ZERO
        assertEquals(x.value, next.value)
        assertEquals(x.value, last.value)
        y.value = x.value.minusMinutes(15)
        assertTrue(greater.value)
        assertFalse(less.value)
        assertEquals(listOf(30L, -15L), seen.map { it.toMinutes() })
    }

    @Test
    fun fixedAndReactiveOffsetsChooseTheCorrespondingInstant() {
        val x = mutableSignalOf(LocalDateTime.of(1970, 1, 1, 0, 0))
        val offset = mutableSignalOf(ZoneOffset.UTC)
        val zone = mutableSignalOf<ZoneId>(ZoneOffset.UTC)
        val fixedZone = x.atZone(ZoneOffset.UTC)
        val dynamicZone = x.atZone(zone)
        val fixed = x.toInstant(ZoneOffset.UTC)
        val dynamic = x.toInstant(offset)
        assertEquals(Instant.EPOCH, dynamic.value)
        assertEquals(fixedZone.value, dynamicZone.value)
        offset.value = ZoneOffset.ofHours(2)
        zone.value = offset.value
        assertEquals(Instant.ofEpochSecond(-7200), dynamic.value)
        assertEquals(dynamic.value, dynamicZone.value.toInstant())
        assertEquals(Instant.EPOCH, fixed.value)
        x.value = x.value.plusHours(2)
        assertEquals(Instant.EPOCH, dynamic.value)
        assertEquals(Instant.ofEpochSecond(7200), fixedZone.value.toInstant())
    }

    @Test
    fun fixedOffsetsFollowSourceChanges() {
        val initial = LocalDateTime.of(2024, 12, 31, 23, 0)
        val offset = Duration.ofHours(1)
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
