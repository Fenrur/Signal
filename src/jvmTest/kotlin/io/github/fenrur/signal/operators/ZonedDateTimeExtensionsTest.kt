package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Period
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ZonedDateTimeExtensionsTest {
    @Test
    fun addingACalendarDayAcrossTheSpringClockChangeTakesTwentyThreeHours() {
        val paris = ZoneId.of("Europe/Paris")
        val x = mutableSignalOf(ZonedDateTime.of(2024, 3, 30, 12, 0, 0, 0, paris))
        val amount = mutableSignalOf(Period.ofDays(1))
        val next = x + amount
        val back = next - amount
        val seen = mutableListOf<Duration>()
        x.durationUntil(next).subscribe { seen.add(it.getOrThrow()) }
        assertEquals(paris, next.zone().value)
        assertEquals(ZoneOffset.ofHours(2), next.offset().value)
        assertEquals(LocalDate.of(2024, 3, 31), next.toLocalDate().value)
        assertEquals(LocalTime.NOON, next.toLocalTime().value)
        assertEquals(Instant.parse("2024-03-31T10:00:00Z"), next.toInstant().value)
        assertEquals(x.value, back.value)
        assertEquals("2024-03-31", next.format(DateTimeFormatter.ISO_LOCAL_DATE).value)
        amount.value = Period.ofDays(2)
        assertEquals(listOf(23L, 47L), seen.map { it.toHours() })
        assertEquals(x.value, back.value)
    }

    @Test
    fun convertingTheZoneCanPreserveEitherLocalTimeOrInstant() {
        val x = mutableSignalOf(Instant.EPOCH.atZone(ZoneOffset.UTC))
        val zone = mutableSignalOf<ZoneId>(ZoneOffset.ofHours(2))
        val fixedLocal = x.withZoneSameLocal(zone.value)
        val fixedInstant = x.withZoneSameInstant(zone.value)
        val local = x.withZoneSameLocal(zone)
        val instant = x.withZoneSameInstant(zone)
        val greater = x gt local
        val less = x lt local
        val equal = x eq instant
        val unequal = x neq instant
        assertEquals(fixedLocal.value, local.value)
        assertEquals(fixedInstant.value, instant.value)
        assertEquals(x.value.toLocalDateTime(), local.toLocalDateTime().value)
        assertEquals(Instant.EPOCH, instant.value.toInstant())
        assertTrue(greater.value)
        assertFalse((x gt instant).value)
        assertFalse((x lt instant).value)
        assertFalse(equal.value)
        assertTrue(unequal.value)
        zone.value = ZoneOffset.ofHours(-5)
        assertTrue(less.value)
        assertFalse(greater.value)
        assertEquals(Instant.EPOCH, instant.value.toInstant())
        assertEquals(19, instant.value.hour)
        zone.value = ZoneOffset.UTC
        assertTrue(equal.value)
        assertFalse(unequal.value)
    }

    @Test
    fun fixedOffsetsFollowSourceChanges() {
        val initial = Instant.EPOCH.atZone(ZoneOffset.UTC)
        val offset = Period.ofDays(1)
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
