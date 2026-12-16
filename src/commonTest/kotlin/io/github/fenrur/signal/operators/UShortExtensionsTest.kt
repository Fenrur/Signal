package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class UShortExtensionsTest {

    @Test
    fun arithmeticTracksBothInputsAndSupportsConstants() {
        val a = mutableSignalOf(10u.toUShort())
        val b = mutableSignalOf(3u.toUShort())
        val variable = listOf(a + b, a - b, a * b, a / b, a % b)
        val constant = listOf(a + 4u.toUShort(), a - 4u.toUShort(), a * 4u.toUShort(), a / 4u.toUShort(), a % 4u.toUShort())
        val events = mutableListOf<UInt>()
        val stop = variable.first().subscribe { events.add(it.getOrThrow()) }

        b.value = 4u.toUShort()
        a.value = 14u.toUShort()
        stop()
        assertEquals(listOf(13u, 14u, 18u), events)
        val expected = listOf(18u, 10u, 56u, 3u, 2u)
        assertEquals(expected, variable.map { it.value })
        assertEquals(expected, constant.map { it.value })
    }

    @Test
    fun divisionAndRemainderRejectZeroAndRecover() {
        val a = mutableSignalOf(11u.toUShort())
        val b = mutableSignalOf(3u.toUShort())
        val quotient = a / b
        val remainder = a % b
        assertFailsWith<ArithmeticException> { a / 0u.toUShort() }
        assertFailsWith<ArithmeticException> { a % 0u.toUShort() }
        b.value = 0u.toUShort()
        assertFailsWith<ArithmeticException> { quotient.value }
        assertFailsWith<ArithmeticException> { remainder.value }
        b.value = 2u.toUShort()
        assertEquals(5u, quotient.value)
        assertEquals(1u, remainder.value)
    }

    @Test
    fun arithmeticWidensButMutationPreservesWidth() {
        val value = mutableSignalOf(UShort.MAX_VALUE)
        val next = value + 1u.toUShort()
        assertEquals(65536u, next.value)
        value.increment()
        assertEquals(UShort.MIN_VALUE, value.value)
        value.decrement()
        assertEquals(UShort.MAX_VALUE, value.value)
    }

    @Test
    fun comparisonsDistinguishEqualityAndOrdering() {
        val a = mutableSignalOf(5u.toUShort())
        val b = mutableSignalOf(5u.toUShort())
        val variable = listOf(a gt b, a gte b, a lt b, a lte b)
        val constant = listOf(a gt 5u.toUShort(), a gte 5u.toUShort(), a lt 5u.toUShort(), a lte 5u.toUShort())
        val equal = listOf(false, true, false, true)
        assertEquals(equal, variable.map { it.value })
        assertEquals(equal, constant.map { it.value })
        a.value = 6u.toUShort()
        b.value = 7u.toUShort()
        assertEquals(listOf(false, false, true, true), variable.map { it.value })
        assertEquals(listOf(true, true, false, false), constant.map { it.value })
    }

    @Test
    fun boundsCanChangeAndRecoverFromEmptyRange() {
        val value = mutableSignalOf(6u.toUShort())
        val low = mutableSignalOf(2u.toUShort())
        val high = mutableSignalOf(5u.toUShort())
        val bounded = value.coerceIn(low, high)
        val floor = value.coerceAtLeast(low)
        val ceiling = value.coerceAtMost(high)
        assertEquals(5u.toUShort(), bounded.value)
        assertEquals(5u.toUShort(), ceiling.value)
        assertEquals(5u.toUShort(), value.coerceIn(2u.toUShort(), 5u.toUShort()).value)
        assertEquals(5u.toUShort(), value.coerceAtMost(5u.toUShort()).value)
        assertEquals(7u.toUShort(), value.coerceAtLeast(7u.toUShort()).value)
        low.value = 7u.toUShort()
        assertFailsWith<IllegalArgumentException> { bounded.value }
        high.value = 8u.toUShort()
        assertEquals(7u.toUShort(), bounded.value)
        assertEquals(7u.toUShort(), floor.value)
        assertEquals(6u.toUShort(), ceiling.value)
    }

    @Test
    fun bitOperationsUseTheDeclaredWidth() {
        val value = mutableSignalOf(12u.toUShort())
        assertEquals(2, value.countOneBits().value)
        assertEquals(2, value.countTrailingZeroBits().value)
        assertEquals(UShort.SIZE_BITS - 4, value.countLeadingZeroBits().value)
        val mask = mutableSignalOf(4u.toUShort())
        val dynamic = listOf(value and mask, value or mask, value xor mask)
        mask.value = 10u.toUShort()
        val expected = listOf(8u.toUShort(), 14u.toUShort(), 6u.toUShort())
        assertEquals(expected, dynamic.map { it.value })
        assertEquals(8u.toUShort(), (value and 10u.toUShort()).value)
        assertEquals(14u.toUShort(), (value or 10u.toUShort()).value)
        assertEquals(6u.toUShort(), (value xor 10u.toUShort()).value)
        assertEquals(value.value.inv(), value.inv().value)
    }

    @Test
    fun conversionsTrackTheirInput() {
        val source = mutableSignalOf(1u.toUShort())
        val asInt = source.toInt()
        val asLong = source.toLong()
        val asFloat = source.toFloat()
        val asDouble = source.toDouble()
        val asByte = source.toByte()
        val asShort = source.toShort()
        val asUInt = source.toUInt()
        val asULong = source.toULong()
        val asUByte = source.toUByte()
        source.value = UShort.MAX_VALUE
        assertEquals(source.value.toInt(), asInt.value)
        assertEquals(source.value.toLong(), asLong.value)
        assertEquals(source.value.toFloat(), asFloat.value)
        assertEquals(source.value.toDouble(), asDouble.value)
        assertEquals(source.value.toByte(), asByte.value)
        assertEquals(source.value.toShort(), asShort.value)
        assertEquals(source.value.toUInt(), asUInt.value)
        assertEquals(source.value.toULong(), asULong.value)
        assertEquals(source.value.toUByte(), asUByte.value)
    }

    @Test
    fun incrementAndDecrementUseDefaultOrExplicitSteps() {
        val source = mutableSignalOf(5u.toUShort())
        source.increment()
        assertEquals(6u.toUShort(), source.value)
        source.increment(3u.toUShort())
        assertEquals(9u.toUShort(), source.value)
        source.decrement()
        assertEquals(8u.toUShort(), source.value)
        source.decrement(2u.toUShort())
        assertEquals(6u.toUShort(), source.value)
    }
}
