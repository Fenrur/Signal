package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class ULongExtensionsTest {

    @Test
    fun arithmeticTracksBothInputsAndSupportsConstants() {
        val a = mutableSignalOf(10uL)
        val b = mutableSignalOf(3uL)
        val variable = listOf(a + b, a - b, a * b, a / b, a % b)
        val constant = listOf(a + 4uL, a - 4uL, a * 4uL, a / 4uL, a % 4uL)
        val events = mutableListOf<ULong>()
        val stop = variable.first().subscribe { events.add(it.getOrThrow()) }

        b.value = 4uL
        a.value = 14uL
        stop()
        assertEquals(listOf(13uL, 14uL, 18uL), events)
        val expected = listOf(18uL, 10uL, 56uL, 3uL, 2uL)
        assertEquals(expected, variable.map { it.value })
        assertEquals(expected, constant.map { it.value })
    }

    @Test
    fun divisionAndRemainderRejectZeroAndRecover() {
        val a = mutableSignalOf(11uL)
        val b = mutableSignalOf(3uL)
        val quotient = a / b
        val remainder = a % b
        assertFailsWith<ArithmeticException> { a / 0uL }
        assertFailsWith<ArithmeticException> { a % 0uL }
        b.value = 0uL
        assertFailsWith<ArithmeticException> { quotient.value }
        assertFailsWith<ArithmeticException> { remainder.value }
        b.value = 2uL
        assertEquals(5uL, quotient.value)
        assertEquals(1uL, remainder.value)
    }

    @Test
    fun unsignedComparisonAndDivisionPreserveTheHighBit() {
        val value = mutableSignalOf(ULong.MAX_VALUE)
        assertTrue((value gt 0uL).value)
        assertEquals(ULong.MAX_VALUE shr 1, (value / 2uL).value)
        value.increment()
        assertEquals(ULong.MIN_VALUE, value.value)
        value.decrement()
        assertEquals(ULong.MAX_VALUE, value.value)
    }

    @Test
    fun comparisonsDistinguishEqualityAndOrdering() {
        val a = mutableSignalOf(5uL)
        val b = mutableSignalOf(5uL)
        val variable = listOf(a gt b, a gte b, a lt b, a lte b)
        val constant = listOf(a gt 5uL, a gte 5uL, a lt 5uL, a lte 5uL)
        val equal = listOf(false, true, false, true)
        assertEquals(equal, variable.map { it.value })
        assertEquals(equal, constant.map { it.value })
        a.value = 6uL
        b.value = 7uL
        assertEquals(listOf(false, false, true, true), variable.map { it.value })
        assertEquals(listOf(true, true, false, false), constant.map { it.value })
    }

    @Test
    fun boundsCanChangeAndRecoverFromEmptyRange() {
        val value = mutableSignalOf(6uL)
        val low = mutableSignalOf(2uL)
        val high = mutableSignalOf(5uL)
        val bounded = value.coerceIn(low, high)
        val floor = value.coerceAtLeast(low)
        val ceiling = value.coerceAtMost(high)
        assertEquals(5uL, bounded.value)
        assertEquals(5uL, ceiling.value)
        assertEquals(5uL, value.coerceIn(2uL, 5uL).value)
        assertEquals(5uL, value.coerceAtMost(5uL).value)
        assertEquals(7uL, value.coerceAtLeast(7uL).value)
        assertEquals(5uL, value.coerceIn(2uL..5uL).value)
        low.value = 7uL
        assertFailsWith<IllegalArgumentException> { bounded.value }
        high.value = 8uL
        assertEquals(7uL, bounded.value)
        assertEquals(7uL, floor.value)
        assertEquals(6uL, ceiling.value)
    }

    @Test
    fun bitOperationsUseTheDeclaredWidth() {
        val value = mutableSignalOf(12uL)
        assertEquals(2, value.countOneBits().value)
        assertEquals(2, value.countTrailingZeroBits().value)
        assertEquals(ULong.SIZE_BITS - 4, value.countLeadingZeroBits().value)
        val mask = mutableSignalOf(4uL)
        val dynamic = listOf(value and mask, value or mask, value xor mask)
        mask.value = 10uL
        val expected = listOf(8uL, 14uL, 6uL)
        assertEquals(expected, dynamic.map { it.value })
        assertEquals(8uL, (value and 10uL).value)
        assertEquals(14uL, (value or 10uL).value)
        assertEquals(6uL, (value xor 10uL).value)
        assertEquals(value.value.inv(), value.inv().value)
    }

    @Test
    fun shiftsAndRotationsUseIntCounts() {
        val value = mutableSignalOf(12uL)
        val count = mutableSignalOf(1)
        val left = value shl count
        val right = value shr count
        count.value = 2
        assertEquals(48uL, left.value)
        assertEquals(3uL, right.value)
        assertEquals(48uL, (value shl 2).value)
        assertEquals(3uL, (value shr 2).value)
        assertEquals(48uL, value.rotateLeft(2).value)
        assertEquals(3uL, value.rotateRight(2).value)
    }

    @Test
    fun conversionsTrackTheirInput() {
        val source = mutableSignalOf(1uL)
        val asInt = source.toInt()
        val asLong = source.toLong()
        val asFloat = source.toFloat()
        val asDouble = source.toDouble()
        val asByte = source.toByte()
        val asShort = source.toShort()
        val asUInt = source.toUInt()
        val asUByte = source.toUByte()
        val asUShort = source.toUShort()
        source.value = ULong.MAX_VALUE
        assertEquals(source.value.toInt(), asInt.value)
        assertEquals(source.value.toLong(), asLong.value)
        assertEquals(source.value.toFloat(), asFloat.value)
        assertEquals(source.value.toDouble(), asDouble.value)
        assertEquals(source.value.toByte(), asByte.value)
        assertEquals(source.value.toShort(), asShort.value)
        assertEquals(source.value.toUInt(), asUInt.value)
        assertEquals(source.value.toUByte(), asUByte.value)
        assertEquals(source.value.toUShort(), asUShort.value)
    }

    @Test
    fun incrementAndDecrementUseDefaultOrExplicitSteps() {
        val source = mutableSignalOf(5uL)
        source.increment()
        assertEquals(6uL, source.value)
        source.increment(3uL)
        assertEquals(9uL, source.value)
        source.decrement()
        assertEquals(8uL, source.value)
        source.decrement(2uL)
        assertEquals(6uL, source.value)
    }
}
