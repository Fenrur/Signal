package io.github.fenrur.signal.operators

import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class IntExtensionsTest {

    @Test
    fun `plus Int adds two signals`() {
        val a = DefaultMutableSignal(10)
        val b = DefaultMutableSignal(20)
        val result = a + b

        assertEquals(30, result.value)
    }

    @Test
    fun `minus Int subtracts two signals`() {
        val a = DefaultMutableSignal(30)
        val b = DefaultMutableSignal(10)
        val result = a - b

        assertEquals(20, result.value)
    }

    @Test
    fun `times Int multiplies two signals`() {
        val a = DefaultMutableSignal(5)
        val b = DefaultMutableSignal(4)
        val result = a * b

        assertEquals(20, result.value)
    }

    @Test
    fun `div Int divides two signals`() {
        val a = DefaultMutableSignal(20)
        val b = DefaultMutableSignal(4)
        val result = a / b

        assertEquals(5, result.value)
    }

    @Test
    fun `rem Int computes remainder`() {
        val a = DefaultMutableSignal(10)
        val b = DefaultMutableSignal(3)
        val result = a % b

        assertEquals(1, result.value)
    }

    @Test
    fun `coerceIn Int clamps value to range`() {
        val value = DefaultMutableSignal(15)
        val min = DefaultMutableSignal(0)
        val max = DefaultMutableSignal(10)
        val result = value.coerceIn(min, max)

        assertEquals(10, result.value)

        value.value = 5
        assertEquals(5, result.value)

        value.value = -5
        assertEquals(0, result.value)
    }

    @Test
    fun `coerceAtLeast Int with signal`() {
        val value = DefaultMutableSignal(5)
        val min = DefaultMutableSignal(10)
        val result = value.coerceAtLeast(min)

        assertEquals(10, result.value)

        value.value = 15
        assertEquals(15, result.value)
    }

    @Test
    fun `coerceAtLeast Int with constant`() {
        val value = DefaultMutableSignal(5)
        val result = value.coerceAtLeast(10)

        assertEquals(10, result.value)

        value.value = 15
        assertEquals(15, result.value)
    }

    @Test
    fun `coerceAtMost Int with signal`() {
        val value = DefaultMutableSignal(15)
        val max = DefaultMutableSignal(10)
        val result = value.coerceAtMost(max)

        assertEquals(10, result.value)

        value.value = 5
        assertEquals(5, result.value)
    }

    @Test
    fun `coerceAtMost Int with constant`() {
        val value = DefaultMutableSignal(15)
        val result = value.coerceAtMost(10)

        assertEquals(10, result.value)
    }

    @Test
    fun `gt Int compares signals`() {
        val a = DefaultMutableSignal(10)
        val b = DefaultMutableSignal(5)
        val result = a gt b

        assertTrue(result.value)

        a.value = 3
        assertFalse(result.value)
    }

    @Test
    fun `lt Int compares signals`() {
        val a = DefaultMutableSignal(3)
        val b = DefaultMutableSignal(5)
        val result = a lt b

        assertTrue(result.value)

        a.value = 10
        assertFalse(result.value)
    }

    @Test
    fun `increment Int increases value`() {
        val signal = mutableSignalOf(10)

        signal.increment()
        assertEquals(11, signal.value)

        signal.increment(5)
        assertEquals(16, signal.value)
    }

    @Test
    fun `decrement Int decreases value`() {
        val signal = mutableSignalOf(10)

        signal.decrement()
        assertEquals(9, signal.value)

        signal.decrement(5)
        assertEquals(4, signal.value)
    }

    @Test
    fun arithmeticTracksBothInputsAndSupportsConstants() {
        val a = mutableSignalOf(10)
        val b = mutableSignalOf(3)
        val variable = listOf(a + b, a - b, a * b, a / b, a % b)
        val constant = listOf(a + 4, a - 4, a * 4, a / 4, a % 4)
        val events = mutableListOf<Int>()
        val stop = variable.first().subscribe { events.add(it.getOrThrow()) }

        b.value = 4
        a.value = 14
        stop()
        assertEquals(listOf(13, 14, 18), events)
        val expected = listOf(18, 10, 56, 3, 2)
        assertEquals(expected, variable.map { it.value })
        assertEquals(expected, constant.map { it.value })
    }

    @Test
    fun divisionAndRemainderRejectZeroAndRecover() {
        val a = mutableSignalOf(11)
        val b = mutableSignalOf(3)
        val quotient = a / b
        val remainder = a % b
        assertFailsWith<ArithmeticException> { a / 0 }
        assertFailsWith<ArithmeticException> { a % 0 }
        b.value = 0
        assertFailsWith<ArithmeticException> { quotient.value }
        assertFailsWith<ArithmeticException> { remainder.value }
        b.value = 2
        assertEquals(5, quotient.value)
        assertEquals(1, remainder.value)
    }

    @Test
    fun unaryOperatorsRespectSignAndResultType() {
        val value = mutableSignalOf(3)
        val positive = +value
        val negative = -value
        val magnitude = value.abs()
        val sign = value.sign()
        value.value = -3
        assertEquals(-3, positive.value)
        assertEquals(3, negative.value)
        assertEquals(3, magnitude.value)
        assertEquals(-1, sign.value)
        value.value = 0
        assertEquals(0, sign.value)
        value.value = Int.MIN_VALUE
        assertEquals(Int.MIN_VALUE, magnitude.value)
        assertEquals(Int.MIN_VALUE, negative.value)
    }

    @Test
    fun comparisonsDistinguishEqualityAndOrdering() {
        val a = mutableSignalOf(5)
        val b = mutableSignalOf(5)
        val variable = listOf(a gt b, a gte b, a lt b, a lte b)
        val constant = listOf(a gt 5, a gte 5, a lt 5, a lte 5)
        val equal = listOf(false, true, false, true)
        assertEquals(equal, variable.map { it.value })
        assertEquals(equal, constant.map { it.value })
        a.value = 6
        b.value = 7
        assertEquals(listOf(false, false, true, true), variable.map { it.value })
        assertEquals(listOf(true, true, false, false), constant.map { it.value })
    }

    @Test
    fun boundsCanChangeAndRecoverFromEmptyRange() {
        val value = mutableSignalOf(6)
        val low = mutableSignalOf(2)
        val high = mutableSignalOf(5)
        val bounded = value.coerceIn(low, high)
        val floor = value.coerceAtLeast(low)
        val ceiling = value.coerceAtMost(high)
        assertEquals(5, bounded.value)
        assertEquals(5, ceiling.value)
        assertEquals(5, value.coerceIn(2, 5).value)
        assertEquals(5, value.coerceAtMost(5).value)
        assertEquals(7, value.coerceAtLeast(7).value)
        assertEquals(5, value.coerceIn(2..5).value)
        low.value = 7
        assertFailsWith<IllegalArgumentException> { bounded.value }
        high.value = 8
        assertEquals(7, bounded.value)
        assertEquals(7, floor.value)
        assertEquals(6, ceiling.value)
    }

    @Test
    fun bitOperationsUseTheDeclaredWidth() {
        val value = mutableSignalOf(12)
        assertEquals(2, value.countOneBits().value)
        assertEquals(2, value.countTrailingZeroBits().value)
        assertEquals(Int.SIZE_BITS - 4, value.countLeadingZeroBits().value)
        val mask = mutableSignalOf(4)
        val dynamic = listOf(value and mask, value or mask, value xor mask)
        mask.value = 10
        val expected = listOf(8, 14, 6)
        assertEquals(expected, dynamic.map { it.value })
        assertEquals(8, (value and 10).value)
        assertEquals(14, (value or 10).value)
        assertEquals(6, (value xor 10).value)
        assertEquals(value.value.inv(), value.inv().value)
    }

    @Test
    fun shiftsAndRotationsUseIntCounts() {
        val value = mutableSignalOf(12)
        val count = mutableSignalOf(1)
        val left = value shl count
        val right = value shr count
        count.value = 2
        assertEquals(48, left.value)
        assertEquals(3, right.value)
        assertEquals(48, (value shl 2).value)
        assertEquals(3, (value shr 2).value)
        assertEquals(48, value.rotateLeft(2).value)
        assertEquals(3, value.rotateRight(2).value)
        value.value = Int.MIN_VALUE
        count.value = 1
        assertEquals(Int.MIN_VALUE shr 1, right.value)
        assertEquals(Int.MIN_VALUE ushr 1, (value ushr count).value)
        assertEquals(Int.MIN_VALUE ushr 1, (value ushr 1).value)
    }

    @Test
    fun conversionsTrackTheirInput() {
        val source = mutableSignalOf(1)
        val asUInt = source.toUInt()
        val asULong = source.toULong()
        val asUByte = source.toUByte()
        val asUShort = source.toUShort()
        source.value = -1
        assertEquals(source.value.toUInt(), asUInt.value)
        assertEquals(source.value.toULong(), asULong.value)
        assertEquals(source.value.toUByte(), asUByte.value)
        assertEquals(source.value.toUShort(), asUShort.value)
    }
}
