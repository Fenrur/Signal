package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class UByteExtensionsTest {

    @Test
    fun arithmeticTracksBothInputsAndSupportsConstants() {
        val a = mutableSignalOf(10u.toUByte())
        val b = mutableSignalOf(3u.toUByte())
        val variable = listOf(a + b, a - b, a * b, a / b, a % b)
        val constant = listOf(a + 4u.toUByte(), a - 4u.toUByte(), a * 4u.toUByte(), a / 4u.toUByte(), a % 4u.toUByte())
        val events = mutableListOf<UInt>()
        val stop = variable.first().subscribe { events.add(it.getOrThrow()) }

        b.value = 4u.toUByte()
        a.value = 14u.toUByte()
        stop()
        assertEquals(listOf(13u, 14u, 18u), events)
        val expected = listOf(18u, 10u, 56u, 3u, 2u)
        assertEquals(expected, variable.map { it.value })
        assertEquals(expected, constant.map { it.value })
    }

    @Test
    fun divisionAndRemainderRejectZeroAndRecover() {
        val a = mutableSignalOf(11u.toUByte())
        val b = mutableSignalOf(3u.toUByte())
        val quotient = a / b
        val remainder = a % b
        assertFailsWith<ArithmeticException> { a / 0u.toUByte() }
        assertFailsWith<ArithmeticException> { a % 0u.toUByte() }
        b.value = 0u.toUByte()
        assertFailsWith<ArithmeticException> { quotient.value }
        assertFailsWith<ArithmeticException> { remainder.value }
        b.value = 2u.toUByte()
        assertEquals(5u, quotient.value)
        assertEquals(1u, remainder.value)
    }

    @Test
    fun arithmeticWidensButMutationPreservesWidth() {
        val value = mutableSignalOf(UByte.MAX_VALUE)
        val next = value + 1u.toUByte()
        assertEquals(256u, next.value)
        value.increment()
        assertEquals(UByte.MIN_VALUE, value.value)
        value.decrement()
        assertEquals(UByte.MAX_VALUE, value.value)
    }

    @Test
    fun comparisonsDistinguishEqualityAndOrdering() {
        val a = mutableSignalOf(5u.toUByte())
        val b = mutableSignalOf(5u.toUByte())
        val variable = listOf(a gt b, a gte b, a lt b, a lte b)
        val constant = listOf(a gt 5u.toUByte(), a gte 5u.toUByte(), a lt 5u.toUByte(), a lte 5u.toUByte())
        val equal = listOf(false, true, false, true)
        assertEquals(equal, variable.map { it.value })
        assertEquals(equal, constant.map { it.value })
        a.value = 6u.toUByte()
        b.value = 7u.toUByte()
        assertEquals(listOf(false, false, true, true), variable.map { it.value })
        assertEquals(listOf(true, true, false, false), constant.map { it.value })
    }

    @Test
    fun boundsCanChangeAndRecoverFromEmptyRange() {
        val value = mutableSignalOf(6u.toUByte())
        val low = mutableSignalOf(2u.toUByte())
        val high = mutableSignalOf(5u.toUByte())
        val bounded = value.coerceIn(low, high)
        val floor = value.coerceAtLeast(low)
        val ceiling = value.coerceAtMost(high)
        assertEquals(5u.toUByte(), bounded.value)
        assertEquals(5u.toUByte(), ceiling.value)
        assertEquals(5u.toUByte(), value.coerceIn(2u.toUByte(), 5u.toUByte()).value)
        assertEquals(5u.toUByte(), value.coerceAtMost(5u.toUByte()).value)
        assertEquals(7u.toUByte(), value.coerceAtLeast(7u.toUByte()).value)
        low.value = 7u.toUByte()
        assertFailsWith<IllegalArgumentException> { bounded.value }
        high.value = 8u.toUByte()
        assertEquals(7u.toUByte(), bounded.value)
        assertEquals(7u.toUByte(), floor.value)
        assertEquals(6u.toUByte(), ceiling.value)
    }

    @Test
    fun bitOperationsUseTheDeclaredWidth() {
        val value = mutableSignalOf(12u.toUByte())
        assertEquals(2, value.countOneBits().value)
        assertEquals(2, value.countTrailingZeroBits().value)
        assertEquals(UByte.SIZE_BITS - 4, value.countLeadingZeroBits().value)
        val mask = mutableSignalOf(4u.toUByte())
        val dynamic = listOf(value and mask, value or mask, value xor mask)
        mask.value = 10u.toUByte()
        val expected = listOf(8u.toUByte(), 14u.toUByte(), 6u.toUByte())
        assertEquals(expected, dynamic.map { it.value })
        assertEquals(8u.toUByte(), (value and 10u.toUByte()).value)
        assertEquals(14u.toUByte(), (value or 10u.toUByte()).value)
        assertEquals(6u.toUByte(), (value xor 10u.toUByte()).value)
        assertEquals(value.value.inv(), value.inv().value)
    }

    @Test
    fun conversionsTrackTheirInput() {
        val source = mutableSignalOf(1u.toUByte())
        val asInt = source.toInt()
        val asLong = source.toLong()
        val asFloat = source.toFloat()
        val asDouble = source.toDouble()
        val asByte = source.toByte()
        val asShort = source.toShort()
        val asUInt = source.toUInt()
        val asULong = source.toULong()
        val asUShort = source.toUShort()
        source.value = UByte.MAX_VALUE
        assertEquals(source.value.toInt(), asInt.value)
        assertEquals(source.value.toLong(), asLong.value)
        assertEquals(source.value.toFloat(), asFloat.value)
        assertEquals(source.value.toDouble(), asDouble.value)
        assertEquals(source.value.toByte(), asByte.value)
        assertEquals(source.value.toShort(), asShort.value)
        assertEquals(source.value.toUInt(), asUInt.value)
        assertEquals(source.value.toULong(), asULong.value)
        assertEquals(source.value.toUShort(), asUShort.value)
    }

    @Test
    fun incrementAndDecrementUseDefaultOrExplicitSteps() {
        val source = mutableSignalOf(5u.toUByte())
        source.increment()
        assertEquals(6u.toUByte(), source.value)
        source.increment(3u.toUByte())
        assertEquals(9u.toUByte(), source.value)
        source.decrement()
        assertEquals(8u.toUByte(), source.value)
        source.decrement(2u.toUByte())
        assertEquals(6u.toUByte(), source.value)
    }
}
