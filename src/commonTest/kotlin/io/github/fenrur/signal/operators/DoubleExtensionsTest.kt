package io.github.fenrur.signal.operators

import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class DoubleExtensionsTest {

    @Test
    fun `plus Double adds two signals`() {
        val a = DefaultMutableSignal(10.5)
        val b = DefaultMutableSignal(20.5)
        val result = a + b

        assertEquals(31.0, result.value)
    }

    @Test
    fun `minus Double subtracts two signals`() {
        val a = DefaultMutableSignal(30.5)
        val b = DefaultMutableSignal(10.5)
        val result = a - b

        assertEquals(20.0, result.value)
    }

    @Test
    fun `times Double multiplies two signals`() {
        val a = DefaultMutableSignal(2.5)
        val b = DefaultMutableSignal(4.0)
        val result = a * b

        assertEquals(10.0, result.value)
    }

    @Test
    fun `div Double divides two signals`() {
        val a = DefaultMutableSignal(10.0)
        val b = DefaultMutableSignal(4.0)
        val result = a / b

        assertEquals(2.5, result.value)
    }

    @Test
    fun `coerceIn Double clamps value to range`() {
        val value = DefaultMutableSignal(15.0)
        val min = DefaultMutableSignal(0.0)
        val max = DefaultMutableSignal(10.0)
        val result = value.coerceIn(min, max)

        assertEquals(10.0, result.value)
    }

    @Test
    fun `coerceAtLeast Double with signal`() {
        val value = DefaultMutableSignal(5.0)
        val min = DefaultMutableSignal(10.0)
        val result = value.coerceAtLeast(min)

        assertEquals(10.0, result.value)
    }

    @Test
    fun `coerceAtMost Double with signal`() {
        val value = DefaultMutableSignal(15.0)
        val max = DefaultMutableSignal(10.0)
        val result = value.coerceAtMost(max)

        assertEquals(10.0, result.value)
    }

    @Test
    fun `gt Double compares signals`() {
        val a = DefaultMutableSignal(10.0)
        val b = DefaultMutableSignal(5.0)
        val result = a gt b

        assertTrue(result.value)
    }

    @Test
    fun `lt Double compares signals`() {
        val a = DefaultMutableSignal(3.0)
        val b = DefaultMutableSignal(5.0)
        val result = a lt b

        assertTrue(result.value)
    }

    @Test
    fun `increment Double increases value`() {
        val signal = mutableSignalOf(10.0)

        signal.increment()
        assertEquals(11.0, signal.value)

        signal.increment(0.5)
        assertEquals(11.5, signal.value)
    }

    @Test
    fun `decrement Double decreases value`() {
        val signal = mutableSignalOf(10.0)

        signal.decrement()
        assertEquals(9.0, signal.value)

        signal.decrement(0.5)
        assertEquals(8.5, signal.value)
    }

    @Test
    fun arithmeticTracksBothInputsAndSupportsConstants() {
        val a = mutableSignalOf(10.0)
        val b = mutableSignalOf(3.0)
        val variable = listOf(a + b, a - b, a * b, a / b, a % b)
        val constant = listOf(a + 4.0, a - 4.0, a * 4.0, a / 4.0, a % 4.0)
        val events = mutableListOf<Double>()
        val stop = variable.first().subscribe { events.add(it.getOrThrow()) }

        b.value = 4.0
        a.value = 14.0
        stop()
        assertEquals(listOf(13.0, 14.0, 18.0), events)
        val expected = listOf(18.0, 10.0, 56.0, 3.5, 2.0)
        assertEquals(expected, variable.map { it.value })
        assertEquals(expected, constant.map { it.value })
    }

    @Test
    fun unaryOperatorsRespectSignAndResultType() {
        val value = mutableSignalOf(3.0)
        val positive = +value
        val negative = -value
        val magnitude = value.abs()
        val sign = value.sign()
        value.value = -3.0
        assertEquals(-3.0, positive.value)
        assertEquals(3.0, negative.value)
        assertEquals(3.0, magnitude.value)
        assertEquals(-1.0, sign.value)
        value.value = 0.0
        assertEquals(0.0, sign.value)
    }

    @Test
    fun comparisonsDistinguishEqualityAndOrdering() {
        val a = mutableSignalOf(5.0)
        val b = mutableSignalOf(5.0)
        val variable = listOf(a gt b, a gte b, a lt b, a lte b)
        val constant = listOf(a gt 5.0, a gte 5.0, a lt 5.0, a lte 5.0)
        val equal = listOf(false, true, false, true)
        assertEquals(equal, variable.map { it.value })
        assertEquals(equal, constant.map { it.value })
        a.value = 6.0
        b.value = 7.0
        assertEquals(listOf(false, false, true, true), variable.map { it.value })
        assertEquals(listOf(true, true, false, false), constant.map { it.value })
    }

    @Test
    fun boundsCanChangeAndRecoverFromEmptyRange() {
        val value = mutableSignalOf(6.0)
        val low = mutableSignalOf(2.0)
        val high = mutableSignalOf(5.0)
        val bounded = value.coerceIn(low, high)
        val floor = value.coerceAtLeast(low)
        val ceiling = value.coerceAtMost(high)
        assertEquals(5.0, bounded.value)
        assertEquals(5.0, ceiling.value)
        assertEquals(5.0, value.coerceIn(2.0, 5.0).value)
        assertEquals(5.0, value.coerceAtMost(5.0).value)
        assertEquals(7.0, value.coerceAtLeast(7.0).value)
        assertEquals(5.0, value.coerceIn(2.0..5.0).value)
        low.value = 7.0
        assertFailsWith<IllegalArgumentException> { bounded.value }
        high.value = 8.0
        assertEquals(7.0, bounded.value)
        assertEquals(7.0, floor.value)
        assertEquals(6.0, ceiling.value)
    }

    @Test
    fun floatingPointSpecialValuesFollowIeeeArithmetic() {
        val source = mutableSignalOf(1.0)
        val divisor = mutableSignalOf(0.0)
        val ratio = source / divisor
        val finite = ratio.isFinite()
        val infinite = ratio.isInfinite()
        val nan = ratio.isNaN()
        assertTrue(infinite.value)
        assertFalse(finite.value)
        assertFalse(nan.value)
        assertTrue((source % divisor).value.isNaN())
        assertTrue((source / 0.0).value.isInfinite())
        source.value = 0.0
        assertTrue(nan.value)
        assertFalse(infinite.value)
        assertFalse((ratio gte 0.0).value)
        divisor.value = 2.0
        assertTrue(finite.value)
    }

    @Test
    fun roundingAndPowersPreservePrecision() {
        val value = mutableSignalOf(-1.5)
        assertEquals(-2.0, value.round().value)
        assertEquals(-2.0, value.floor().value)
        assertEquals(-1.0, value.ceil().value)
        assertEquals(-1.0, value.truncate().value)
        assertEquals(-1, value.roundToInt().value)
        assertEquals(-1L, value.roundToLong().value)
        assertEquals((-1.5).toBits(), value.toBits().value)
        val root = value.sqrt()
        assertTrue(root.value.isNaN())
        value.value = 4.0
        assertEquals(2.0, root.value)
        assertEquals(16.0, value.pow(2).value)
        assertEquals(2.0, value.pow(0.5).value)
        val exponent = mutableSignalOf(2.0)
        val power = value.pow(exponent)
        exponent.value = 3.0
        assertEquals(64.0, power.value)
    }

    @Test
    fun conversionsTrackTheirInput() {
        val source = mutableSignalOf(1.0)
        val asUInt = source.toUInt()
        val asULong = source.toULong()
        source.value = -1.0
        assertEquals(source.value.toUInt(), asUInt.value)
        assertEquals(source.value.toULong(), asULong.value)
    }
}
