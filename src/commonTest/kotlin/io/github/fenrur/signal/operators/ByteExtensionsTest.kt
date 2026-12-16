package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class ByteExtensionsTest {

    @Test
    fun arithmeticTracksBothInputsAndSupportsConstants() {
        val a = mutableSignalOf(10.toByte())
        val b = mutableSignalOf(3.toByte())
        val variable = listOf(a + b, a - b, a * b, a / b, a % b)
        val constant = listOf(a + 4.toByte(), a - 4.toByte(), a * 4.toByte(), a / 4.toByte(), a % 4.toByte())
        val events = mutableListOf<Int>()
        val stop = variable.first().subscribe { events.add(it.getOrThrow()) }

        b.value = 4.toByte()
        a.value = 14.toByte()
        stop()
        assertEquals(listOf(13, 14, 18), events)
        val expected = listOf(18, 10, 56, 3, 2)
        assertEquals(expected, variable.map { it.value })
        assertEquals(expected, constant.map { it.value })
    }

    @Test
    fun divisionAndRemainderRejectZeroAndRecover() {
        val a = mutableSignalOf(11.toByte())
        val b = mutableSignalOf(3.toByte())
        val quotient = a / b
        val remainder = a % b
        assertFailsWith<ArithmeticException> { a / 0.toByte() }
        assertFailsWith<ArithmeticException> { a % 0.toByte() }
        b.value = 0.toByte()
        assertFailsWith<ArithmeticException> { quotient.value }
        assertFailsWith<ArithmeticException> { remainder.value }
        b.value = 2.toByte()
        assertEquals(5, quotient.value)
        assertEquals(1, remainder.value)
    }

    @Test
    fun unaryOperatorsRespectSignAndResultType() {
        val value = mutableSignalOf(3.toByte())
        val positive = +value
        val negative = -value
        val magnitude = value.abs()
        val sign = value.sign()
        value.value = (-3).toByte()
        assertEquals(-3, positive.value)
        assertEquals(3, negative.value)
        assertEquals(3, magnitude.value)
        assertEquals(-1, sign.value)
        value.value = 0.toByte()
        assertEquals(0, sign.value)
        value.value = Byte.MIN_VALUE
        assertEquals(128, magnitude.value)
        assertEquals(128, negative.value)
    }

    @Test
    fun arithmeticWidensButMutationPreservesWidth() {
        val value = mutableSignalOf(Byte.MAX_VALUE)
        val next = value + 1.toByte()
        assertEquals(128, next.value)
        value.increment()
        assertEquals(Byte.MIN_VALUE, value.value)
        value.decrement()
        assertEquals(Byte.MAX_VALUE, value.value)
    }

    @Test
    fun comparisonsDistinguishEqualityAndOrdering() {
        val a = mutableSignalOf(5.toByte())
        val b = mutableSignalOf(5.toByte())
        val variable = listOf(a gt b, a gte b, a lt b, a lte b)
        val constant = listOf(a gt 5.toByte(), a gte 5.toByte(), a lt 5.toByte(), a lte 5.toByte())
        val equal = listOf(false, true, false, true)
        assertEquals(equal, variable.map { it.value })
        assertEquals(equal, constant.map { it.value })
        a.value = 6.toByte()
        b.value = 7.toByte()
        assertEquals(listOf(false, false, true, true), variable.map { it.value })
        assertEquals(listOf(true, true, false, false), constant.map { it.value })
    }

    @Test
    fun boundsCanChangeAndRecoverFromEmptyRange() {
        val value = mutableSignalOf(6.toByte())
        val low = mutableSignalOf(2.toByte())
        val high = mutableSignalOf(5.toByte())
        val bounded = value.coerceIn(low, high)
        val floor = value.coerceAtLeast(low)
        val ceiling = value.coerceAtMost(high)
        assertEquals(5.toByte(), bounded.value)
        assertEquals(5.toByte(), ceiling.value)
        assertEquals(5.toByte(), value.coerceIn(2.toByte(), 5.toByte()).value)
        assertEquals(5.toByte(), value.coerceAtMost(5.toByte()).value)
        assertEquals(7.toByte(), value.coerceAtLeast(7.toByte()).value)
        low.value = 7.toByte()
        assertFailsWith<IllegalArgumentException> { bounded.value }
        high.value = 8.toByte()
        assertEquals(7.toByte(), bounded.value)
        assertEquals(7.toByte(), floor.value)
        assertEquals(6.toByte(), ceiling.value)
    }

    @Test
    fun bitOperationsUseTheDeclaredWidth() {
        val value = mutableSignalOf(12.toByte())
        assertEquals(2, value.countOneBits().value)
        assertEquals(2, value.countTrailingZeroBits().value)
        assertEquals(Byte.SIZE_BITS - 4, value.countLeadingZeroBits().value)
    }

    @Test
    fun conversionsTrackTheirInput() {
        val source = mutableSignalOf(1.toByte())
        val asUInt = source.toUInt()
        val asULong = source.toULong()
        val asUByte = source.toUByte()
        val asUShort = source.toUShort()
        source.value = (-1).toByte()
        assertEquals(source.value.toUInt(), asUInt.value)
        assertEquals(source.value.toULong(), asULong.value)
        assertEquals(source.value.toUByte(), asUByte.value)
        assertEquals(source.value.toUShort(), asUShort.value)
    }

    @Test
    fun incrementAndDecrementUseDefaultOrExplicitSteps() {
        val source = mutableSignalOf(5.toByte())
        source.increment()
        assertEquals(6.toByte(), source.value)
        source.increment(3.toByte())
        assertEquals(9.toByte(), source.value)
        source.decrement()
        assertEquals(8.toByte(), source.value)
        source.decrement(2.toByte())
        assertEquals(6.toByte(), source.value)
    }
}
