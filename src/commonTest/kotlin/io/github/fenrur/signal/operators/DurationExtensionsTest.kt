package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class DurationExtensionsTest {

    @Test
    fun `arithmetic observes both duration and scalar operands`() {
        val x = mutableSignalOf(6.seconds)
        val y = mutableSignalOf(2.seconds)
        val n = mutableSignalOf(3)
        val values = listOf(x + y, x + 1.seconds, x - y, x - 1.seconds, -x, x * n, x * 2, x / n, x / 2)
        val comparisons = listOf(x gt y, x lt y)
        val ratio = x / y
        val perSecond = x / 1.seconds
        assertEquals(listOf(8, 7, 4, 5, -6, 18, 12, 2, 3), values.map { it.value.inWholeSeconds.toInt() })
        assertEquals(listOf(true, false), comparisons.map { it.value })
        assertEquals(3.0, ratio.value)
        assertEquals(6.0, perSecond.value)
        n.value = 2
        y.value = 12.seconds
        assertEquals(0.5, ratio.value)
        assertEquals(listOf(false, true), comparisons.map { it.value })
        assertEquals(12.seconds, values[5].value)
        assertEquals(3.seconds, values[7].value)
    }

    @Test
    fun `whole units truncate and flags track negative and infinite values`() {
        val x = mutableSignalOf(1_500.milliseconds)
        val units = listOf(
            x.inWholeDays(), x.inWholeHours(), x.inWholeMinutes(), x.inWholeSeconds(),
            x.inWholeMilliseconds(), x.inWholeMicroseconds(), x.inWholeNanoseconds()
        )
        val flags = listOf(x.isPositive(), x.isNegative(), x.isFinite(), x.isInfinite())
        val absolute = x.abs()
        val iso = x.toIsoString()
        assertEquals(listOf(0L, 0L, 0L, 1L, 1500L, 1_500_000L, 1_500_000_000L), units.map { it.value })
        assertEquals(listOf(true, false, true, false), flags.map { it.value })
        x.value = (-2).seconds
        assertEquals(2.seconds, absolute.value)
        assertEquals((-2).seconds.toIsoString(), iso.value)
        assertEquals(listOf(false, true, true, false), flags.map { it.value })
        x.value = Duration.INFINITE
        assertEquals(listOf(true, false, false, true), flags.map { it.value })
    }
}
