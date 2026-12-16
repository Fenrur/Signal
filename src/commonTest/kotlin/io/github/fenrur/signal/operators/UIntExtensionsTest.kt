package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class UIntExtensionsTest {

    @Test
    fun arithmeticTracksBothInputsAndSupportsConstants() {
        val a = mutableSignalOf(10u)
        val b = mutableSignalOf(3u)
        val variable = listOf(a + b, a - b, a * b, a / b, a % b)
        val constant = listOf(a + 4u, a - 4u, a * 4u, a / 4u, a % 4u)
        val events = mutableListOf<UInt>()
        val stop = variable.first().subscribe { events.add(it.getOrThrow()) }

        b.value = 4u
        a.value = 14u
        stop()
        assertEquals(listOf(13u, 14u, 18u), events)
        val expected = listOf(18u, 10u, 56u, 3u, 2u)
        assertEquals(expected, variable.map { it.value })
        assertEquals(expected, constant.map { it.value })
    }

    @Test
    fun divisionAndRemainderRejectZeroAndRecover() {
        val a = mutableSignalOf(11u)
        val b = mutableSignalOf(3u)
        val quotient = a / b
        val remainder = a % b
        assertFailsWith<ArithmeticException> { a / 0u }
        assertFailsWith<ArithmeticException> { a % 0u }
        b.value = 0u
        assertFailsWith<ArithmeticException> { quotient.value }
        assertFailsWith<ArithmeticException> { remainder.value }
        b.value = 2u
        assertEquals(5u, quotient.value)
        assertEquals(1u, remainder.value)
    }

    @Test
    fun unsignedComparisonAndDivisionPreserveTheHighBit() {
        val value = mutableSignalOf(UInt.MAX_VALUE)
        assertTrue((value gt 0u).value)
        assertEquals(UInt.MAX_VALUE shr 1, (value / 2u).value)
        value.increment()
        assertEquals(UInt.MIN_VALUE, value.value)
        value.decrement()
        assertEquals(UInt.MAX_VALUE, value.value)
    }

    @Test
    fun comparisonsDistinguishEqualityAndOrdering() {
        val a = mutableSignalOf(5u)
        val b = mutableSignalOf(5u)
        val variable = listOf(a gt b, a gte b, a lt b, a lte b)
        val constant = listOf(a gt 5u, a gte 5u, a lt 5u, a lte 5u)
        val equal = listOf(false, true, false, true)
        assertEquals(equal, variable.map { it.value })
        assertEquals(equal, constant.map { it.value })
        a.value = 6u
        b.value = 7u
        assertEquals(listOf(false, false, true, true), variable.map { it.value })
        assertEquals(listOf(true, true, false, false), constant.map { it.value })
    }

    @Test
    fun boundsCanChangeAndRecoverFromEmptyRange() {
        val value = mutableSignalOf(6u)
        val low = mutableSignalOf(2u)
        val high = mutableSignalOf(5u)
        val bounded = value.coerceIn(low, high)
        val floor = value.coerceAtLeast(low)
        val ceiling = value.coerceAtMost(high)
        assertEquals(5u, bounded.value)
        assertEquals(5u, ceiling.value)
        assertEquals(5u, value.coerceIn(2u, 5u).value)
        assertEquals(5u, value.coerceAtMost(5u).value)
        assertEquals(7u, value.coerceAtLeast(7u).value)
        assertEquals(5u, value.coerceIn(2u..5u).value)
        low.value = 7u
        assertFailsWith<IllegalArgumentException> { bounded.value }
        high.value = 8u
        assertEquals(7u, bounded.value)
        assertEquals(7u, floor.value)
        assertEquals(6u, ceiling.value)
    }

    @Test
    fun bitOperationsUseTheDeclaredWidth() {
        val value = mutableSignalOf(12u)
        assertEquals(2, value.countOneBits().value)
        assertEquals(2, value.countTrailingZeroBits().value)
        assertEquals(UInt.SIZE_BITS - 4, value.countLeadingZeroBits().value)
        val mask = mutableSignalOf(4u)
        val dynamic = listOf(value and mask, value or mask, value xor mask)
        mask.value = 10u
        val expected = listOf(8u, 14u, 6u)
        assertEquals(expected, dynamic.map { it.value })
        assertEquals(8u, (value and 10u).value)
        assertEquals(14u, (value or 10u).value)
        assertEquals(6u, (value xor 10u).value)
        assertEquals(value.value.inv(), value.inv().value)
    }

    @Test
    fun shiftsAndRotationsUseIntCounts() {
        val value = mutableSignalOf(12u)
        val count = mutableSignalOf(1)
        val left = value shl count
        val right = value shr count
        count.value = 2
        assertEquals(48u, left.value)
        assertEquals(3u, right.value)
        assertEquals(48u, (value shl 2).value)
        assertEquals(3u, (value shr 2).value)
        assertEquals(48u, value.rotateLeft(2).value)
        assertEquals(3u, value.rotateRight(2).value)
    }

    @Test
    fun conversionsTrackTheirInput() {
        val source = mutableSignalOf(1u)
        val asInt = source.toInt()
        val asLong = source.toLong()
        val asFloat = source.toFloat()
        val asDouble = source.toDouble()
        val asByte = source.toByte()
        val asShort = source.toShort()
        val asULong = source.toULong()
        val asUByte = source.toUByte()
        val asUShort = source.toUShort()
        source.value = UInt.MAX_VALUE
        assertEquals(source.value.toInt(), asInt.value)
        assertEquals(source.value.toLong(), asLong.value)
        assertEquals(source.value.toFloat(), asFloat.value)
        assertEquals(source.value.toDouble(), asDouble.value)
        assertEquals(source.value.toByte(), asByte.value)
        assertEquals(source.value.toShort(), asShort.value)
        assertEquals(source.value.toULong(), asULong.value)
        assertEquals(source.value.toUByte(), asUByte.value)
        assertEquals(source.value.toUShort(), asUShort.value)
    }

    @Test
    fun incrementAndDecrementUseDefaultOrExplicitSteps() {
        val source = mutableSignalOf(5u)
        source.increment()
        assertEquals(6u, source.value)
        source.increment(3u)
        assertEquals(9u, source.value)
        source.decrement()
        assertEquals(8u, source.value)
        source.decrement(2u)
        assertEquals(6u, source.value)
    }
}
