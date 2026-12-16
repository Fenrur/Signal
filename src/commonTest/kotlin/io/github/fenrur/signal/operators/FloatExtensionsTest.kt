package io.github.fenrur.signal.operators

import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class FloatExtensionsTest {

    @Test
    fun `plus Float adds two signals`() {
        val a = DefaultMutableSignal(10.5f)
        val b = DefaultMutableSignal(20.5f)
        val result = a + b

        assertEquals(31.0f, result.value)
    }

    @Test
    fun `minus Float subtracts two signals`() {
        val a = DefaultMutableSignal(30.5f)
        val b = DefaultMutableSignal(10.5f)
        val result = a - b

        assertEquals(20.0f, result.value)
    }

    @Test
    fun `times Float multiplies two signals`() {
        val a = DefaultMutableSignal(2.5f)
        val b = DefaultMutableSignal(4.0f)
        val result = a * b

        assertEquals(10.0f, result.value)
    }

    @Test
    fun `div Float divides two signals`() {
        val a = DefaultMutableSignal(10.0f)
        val b = DefaultMutableSignal(4.0f)
        val result = a / b

        assertEquals(2.5f, result.value)
    }

    @Test
    fun arithmeticTracksBothInputsAndSupportsConstants() {
        val a = mutableSignalOf(10f)
        val b = mutableSignalOf(3f)
        val variable = listOf(a + b, a - b, a * b, a / b, a % b)
        val constant = listOf(a + 4f, a - 4f, a * 4f, a / 4f, a % 4f)
        val events = mutableListOf<Float>()
        val stop = variable.first().subscribe { events.add(it.getOrThrow()) }

        b.value = 4f
        a.value = 14f
        stop()
        assertEquals(listOf(13f, 14f, 18f), events)
        val expected = listOf(18f, 10f, 56f, 3.5f, 2f)
        assertEquals(expected, variable.map { it.value })
        assertEquals(expected, constant.map { it.value })
    }

    @Test
    fun unaryOperatorsRespectSignAndResultType() {
        val value = mutableSignalOf(3f)
        val positive = +value
        val negative = -value
        val magnitude = value.abs()
        val sign = value.sign()
        value.value = -3f
        assertEquals(-3f, positive.value)
        assertEquals(3f, negative.value)
        assertEquals(3f, magnitude.value)
        assertEquals(-1f, sign.value)
        value.value = 0f
        assertEquals(0f, sign.value)
    }

    @Test
    fun comparisonsDistinguishEqualityAndOrdering() {
        val a = mutableSignalOf(5f)
        val b = mutableSignalOf(5f)
        val variable = listOf(a gt b, a gte b, a lt b, a lte b)
        val constant = listOf(a gt 5f, a gte 5f, a lt 5f, a lte 5f)
        val equal = listOf(false, true, false, true)
        assertEquals(equal, variable.map { it.value })
        assertEquals(equal, constant.map { it.value })
        a.value = 6f
        b.value = 7f
        assertEquals(listOf(false, false, true, true), variable.map { it.value })
        assertEquals(listOf(true, true, false, false), constant.map { it.value })
    }

    @Test
    fun boundsCanChangeAndRecoverFromEmptyRange() {
        val value = mutableSignalOf(6f)
        val low = mutableSignalOf(2f)
        val high = mutableSignalOf(5f)
        val bounded = value.coerceIn(low, high)
        val floor = value.coerceAtLeast(low)
        val ceiling = value.coerceAtMost(high)
        assertEquals(5f, bounded.value)
        assertEquals(5f, ceiling.value)
        assertEquals(5f, value.coerceIn(2f, 5f).value)
        assertEquals(5f, value.coerceAtMost(5f).value)
        assertEquals(7f, value.coerceAtLeast(7f).value)
        assertEquals(5f, value.coerceIn(2f..5f).value)
        low.value = 7f
        assertFailsWith<IllegalArgumentException> { bounded.value }
        high.value = 8f
        assertEquals(7f, bounded.value)
        assertEquals(7f, floor.value)
        assertEquals(6f, ceiling.value)
    }

    @Test
    fun floatingPointSpecialValuesFollowIeeeArithmetic() {
        val source = mutableSignalOf(1f)
        val divisor = mutableSignalOf(0f)
        val ratio = source / divisor
        val finite = ratio.isFinite()
        val infinite = ratio.isInfinite()
        val nan = ratio.isNaN()
        assertTrue(infinite.value)
        assertFalse(finite.value)
        assertFalse(nan.value)
        assertTrue((source % divisor).value.isNaN())
        assertTrue((source / 0f).value.isInfinite())
        source.value = 0f
        assertTrue(nan.value)
        assertFalse(infinite.value)
        assertFalse((ratio gte 0f).value)
        divisor.value = 2f
        assertTrue(finite.value)
    }

    @Test
    fun roundingAndPowersPreservePrecision() {
        val value = mutableSignalOf(-1.5f)
        assertEquals(-2f, value.round().value)
        assertEquals(-2f, value.floor().value)
        assertEquals(-1f, value.ceil().value)
        assertEquals(-1f, value.truncate().value)
        assertEquals(-1, value.roundToInt().value)
        assertEquals(-1L, value.roundToLong().value)
        assertEquals((-1.5f).toBits(), value.toBits().value)
        val root = value.sqrt()
        assertTrue(root.value.isNaN())
        value.value = 4f
        assertEquals(2f, root.value)
        assertEquals(16f, value.pow(2).value)
        assertEquals(2f, value.pow(0.5f).value)
        val exponent = mutableSignalOf(2f)
        val power = value.pow(exponent)
        exponent.value = 3f
        assertEquals(64f, power.value)
    }

    @Test
    fun conversionsTrackTheirInput() {
        val source = mutableSignalOf(1f)
        val asUInt = source.toUInt()
        val asULong = source.toULong()
        source.value = -1f
        assertEquals(source.value.toUInt(), asUInt.value)
        assertEquals(source.value.toULong(), asULong.value)
    }

    @Test
    fun incrementAndDecrementUseDefaultOrExplicitSteps() {
        val source = mutableSignalOf(5f)
        source.increment()
        assertEquals(6f, source.value)
        source.increment(3f)
        assertEquals(9f, source.value)
        source.decrement()
        assertEquals(8f, source.value)
        source.decrement(2f)
        assertEquals(6f, source.value)
    }
}
