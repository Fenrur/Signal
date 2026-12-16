package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class ShortExtensionsTest {

    @Test
    fun arithmeticTracksBothInputsAndSupportsConstants() {
        val a = mutableSignalOf(10.toShort())
        val b = mutableSignalOf(3.toShort())
        val variable = listOf(a + b, a - b, a * b, a / b, a % b)
        val constant = listOf(a + 4.toShort(), a - 4.toShort(), a * 4.toShort(), a / 4.toShort(), a % 4.toShort())
        val events = mutableListOf<Int>()
        val stop = variable.first().subscribe { events.add(it.getOrThrow()) }

        b.value = 4.toShort()
        a.value = 14.toShort()
        stop()
        assertEquals(listOf(13, 14, 18), events)
        val expected = listOf(18, 10, 56, 3, 2)
        assertEquals(expected, variable.map { it.value })
        assertEquals(expected, constant.map { it.value })
    }

    @Test
    fun divisionAndRemainderRejectZeroAndRecover() {
        val a = mutableSignalOf(11.toShort())
        val b = mutableSignalOf(3.toShort())
        val quotient = a / b
        val remainder = a % b
        assertFailsWith<ArithmeticException> { a / 0.toShort() }
        assertFailsWith<ArithmeticException> { a % 0.toShort() }
        b.value = 0.toShort()
        assertFailsWith<ArithmeticException> { quotient.value }
        assertFailsWith<ArithmeticException> { remainder.value }
        b.value = 2.toShort()
        assertEquals(5, quotient.value)
        assertEquals(1, remainder.value)
    }

    @Test
    fun unaryOperatorsRespectSignAndResultType() {
        val value = mutableSignalOf(3.toShort())
        val positive = +value
        val negative = -value
        val magnitude = value.abs()
        val sign = value.sign()
        value.value = (-3).toShort()
        assertEquals(-3, positive.value)
        assertEquals(3, negative.value)
        assertEquals(3, magnitude.value)
        assertEquals(-1, sign.value)
        value.value = 0.toShort()
        assertEquals(0, sign.value)
        value.value = Short.MIN_VALUE
        assertEquals(32768, magnitude.value)
        assertEquals(32768, negative.value)
    }

    @Test
    fun arithmeticWidensButMutationPreservesWidth() {
        val value = mutableSignalOf(Short.MAX_VALUE)
        val next = value + 1.toShort()
        assertEquals(32768, next.value)
        value.increment()
        assertEquals(Short.MIN_VALUE, value.value)
        value.decrement()
        assertEquals(Short.MAX_VALUE, value.value)
    }

    @Test
    fun comparisonsDistinguishEqualityAndOrdering() {
        val a = mutableSignalOf(5.toShort())
        val b = mutableSignalOf(5.toShort())
        val variable = listOf(a gt b, a gte b, a lt b, a lte b)
        val constant = listOf(a gt 5.toShort(), a gte 5.toShort(), a lt 5.toShort(), a lte 5.toShort())
        val equal = listOf(false, true, false, true)
        assertEquals(equal, variable.map { it.value })
        assertEquals(equal, constant.map { it.value })
        a.value = 6.toShort()
        b.value = 7.toShort()
        assertEquals(listOf(false, false, true, true), variable.map { it.value })
        assertEquals(listOf(true, true, false, false), constant.map { it.value })
    }

    @Test
    fun boundsCanChangeAndRecoverFromEmptyRange() {
        val value = mutableSignalOf(6.toShort())
        val low = mutableSignalOf(2.toShort())
        val high = mutableSignalOf(5.toShort())
        val bounded = value.coerceIn(low, high)
        val floor = value.coerceAtLeast(low)
        val ceiling = value.coerceAtMost(high)
        assertEquals(5.toShort(), bounded.value)
        assertEquals(5.toShort(), ceiling.value)
        assertEquals(5.toShort(), value.coerceIn(2.toShort(), 5.toShort()).value)
        assertEquals(5.toShort(), value.coerceAtMost(5.toShort()).value)
        assertEquals(7.toShort(), value.coerceAtLeast(7.toShort()).value)
        low.value = 7.toShort()
        assertFailsWith<IllegalArgumentException> { bounded.value }
        high.value = 8.toShort()
        assertEquals(7.toShort(), bounded.value)
        assertEquals(7.toShort(), floor.value)
        assertEquals(6.toShort(), ceiling.value)
    }

    @Test
    fun bitOperationsUseTheDeclaredWidth() {
        val value = mutableSignalOf(12.toShort())
        assertEquals(2, value.countOneBits().value)
        assertEquals(2, value.countTrailingZeroBits().value)
        assertEquals(Short.SIZE_BITS - 4, value.countLeadingZeroBits().value)
    }

    @Test
    fun conversionsTrackTheirInput() {
        val source = mutableSignalOf(1.toShort())
        val asUInt = source.toUInt()
        val asULong = source.toULong()
        val asUByte = source.toUByte()
        val asUShort = source.toUShort()
        source.value = (-1).toShort()
        assertEquals(source.value.toUInt(), asUInt.value)
        assertEquals(source.value.toULong(), asULong.value)
        assertEquals(source.value.toUByte(), asUByte.value)
        assertEquals(source.value.toUShort(), asUShort.value)
    }

    @Test
    fun incrementAndDecrementUseDefaultOrExplicitSteps() {
        val source = mutableSignalOf(5.toShort())
        source.increment()
        assertEquals(6.toShort(), source.value)
        source.increment(3.toShort())
        assertEquals(9.toShort(), source.value)
        source.decrement()
        assertEquals(8.toShort(), source.value)
        source.decrement(2.toShort())
        assertEquals(6.toShort(), source.value)
    }
}
