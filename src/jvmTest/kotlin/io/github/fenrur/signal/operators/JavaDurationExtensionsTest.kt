package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class JavaDurationExtensionsTest {
    @Test
    fun arithmeticAndComparisonFollowBothOperands() {
        val x = mutableSignalOf(Duration.ofMinutes(3))
        val y = mutableSignalOf(Duration.ofMinutes(1))
        val sum = x + y
        val difference = x - y
        val opposite = -x
        val greater = x gt y
        val less = x lt y
        val magnitude = x.abs()
        val zero = x.isZero()
        val negative = x.isNegative()
        val seen = mutableListOf<Duration>()
        sum.subscribe { seen.add(it.getOrThrow()) }
        assertEquals(Duration.ofMinutes(2), difference.value)
        assertTrue(greater.value)
        assertFalse(less.value)
        x.value = Duration.ZERO
        assertTrue(zero.value)
        x.value = Duration.ofMinutes(-1)
        assertTrue(negative.value)
        assertEquals(y.value, magnitude.value)
        assertEquals(y.value, opposite.value)
        y.value = Duration.ofMinutes(2)
        assertTrue(less.value)
        assertEquals(Duration.ofMinutes(-3), difference.value)
        assertEquals(listOf(4L, 1L, 0L, 1L), seen.map { it.toMinutes() })
    }

    @Test
    fun scalingAndUnitConversionPreserveNanoseconds() {
        val x = mutableSignalOf(Duration.ofHours(25).plusNanos(7))
        val factor = mutableSignalOf(2L)
        val scaled = x * factor
        val halved = x / factor
        val nanos = x.nano()
        val seconds = x.seconds()
        val total = x.toNanos()
        assertEquals(1L, x.toDays().value)
        assertEquals(25L, x.toHours().value)
        assertEquals(1500L, x.toMinutes().value)
        assertEquals(90_000_000L, x.toMillis().value)
        assertEquals(90_000_000_000_007L, total.value)
        assertEquals(90_000L, seconds.value)
        assertEquals(7, nanos.value)
        assertEquals(Duration.ofHours(50).plusNanos(14), scaled.value)
        assertEquals(Duration.ofMinutes(750).plusNanos(3), halved.value)
        factor.value = 0L
        assertEquals(Duration.ZERO, scaled.value)
        assertFailsWith<ArithmeticException> { halved.value }
        x.value = Duration.ofNanos(-1)
        assertEquals(-1L, seconds.value)
        assertEquals(999_999_999, nanos.value)
        assertEquals(-1L, total.value)
    }

    @Test
    fun fixedOffsetsFollowSourceChanges() {
        val initial = Duration.ofMinutes(2)
        val offset = Duration.ofMinutes(1)
        val x = mutableSignalOf(initial)
        val later = x + offset
        val earlier = x - offset
        assertEquals(initial.plus(offset), later.value)
        assertEquals(initial.minus(offset), earlier.value)
        x.value = later.value
        assertEquals(x.value.plus(offset), later.value)
        assertEquals(x.value.minus(offset), earlier.value)
        assertEquals(x.value.multipliedBy(2), (x * 2).value)
        assertEquals(x.value.dividedBy(2), (x / 2).value)
    }
}
