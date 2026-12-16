package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JavaInstantExtensionsTest {
    @Test
    fun arithmeticAndComparisonCrossTheEpoch() {
        val x = mutableSignalOf(Instant.EPOCH)
        val y = mutableSignalOf(Instant.ofEpochSecond(1))
        val offset = mutableSignalOf(Duration.ofNanos(1))
        val shifted = x + offset
        val earlier = x - offset
        val span = x.durationUntil(y)
        val gt = x gt y
        val lt = x lt y
        val seen = mutableListOf<Duration>()
        span.subscribe { seen.add(it.getOrThrow()) }
        assertEquals(Instant.ofEpochSecond(0, 1), shifted.value)
        assertEquals(-1L, earlier.epochSecond().value)
        assertEquals(999_999_999, earlier.nano().value)
        assertEquals(-1L, earlier.toEpochMilli().value)
        assertFalse(gt.value)
        assertTrue(lt.value)
        x.value = y.value
        y.value = Instant.EPOCH
        offset.value = Duration.ofSeconds(2)
        assertTrue(gt.value)
        assertFalse(lt.value)
        assertEquals(Instant.ofEpochSecond(3), shifted.value)
        assertEquals(Instant.ofEpochSecond(-1), earlier.value)
        assertEquals(listOf(1L, 0L, -1L), seen.map { it.seconds })
    }

    @Test
    fun zoneCanBeFixedOrReactive() {
        val x = mutableSignalOf(Instant.EPOCH)
        val zone = mutableSignalOf<ZoneId>(ZoneOffset.UTC)
        val fixed = x.atZone(ZoneOffset.UTC)
        val dynamic = x.atZone(zone)
        assertEquals(fixed.value, dynamic.value)
        zone.value = ZoneOffset.ofHours(-5)
        assertEquals(1969, dynamic.value.year)
        assertEquals(1970, fixed.value.year)
        x.value = Instant.ofEpochSecond(18_000L)
        assertEquals(0, dynamic.value.hour)
        assertEquals(5, fixed.value.hour)
    }

    @Test
    fun fixedOffsetsFollowSourceChanges() {
        val initial = Instant.EPOCH
        val offset = Duration.ofMillis(1)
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
