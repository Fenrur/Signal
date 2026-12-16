package io.github.fenrur.signal.operators

import io.github.fenrur.signal.impl.DefaultMutableSignal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class LongExtensionsTest {

    @Test
    fun `plus Long adds two signals`() {
        val a = DefaultMutableSignal(10L)
        val b = DefaultMutableSignal(20L)
        val result = a + b

        assertEquals(30L, result.value)
    }

    @Test
    fun `minus Long subtracts two signals`() {
        val a = DefaultMutableSignal(30L)
        val b = DefaultMutableSignal(10L)
        val result = a - b

        assertEquals(20L, result.value)
    }

    @Test
    fun `times Long multiplies two signals`() {
        val a = DefaultMutableSignal(5L)
        val b = DefaultMutableSignal(4L)
        val result = a * b

        assertEquals(20L, result.value)
    }

    @Test
    fun `div Long divides two signals`() {
        val a = DefaultMutableSignal(20L)
        val b = DefaultMutableSignal(4L)
        val result = a / b

        assertEquals(5L, result.value)
    }

    @Test
    fun `rem Long computes remainder`() {
        val a = DefaultMutableSignal(10L)
        val b = DefaultMutableSignal(3L)
        val result = a % b

        assertEquals(1L, result.value)
    }

    @Test
    fun `coerceIn Long clamps value to range`() {
        val value = DefaultMutableSignal(15L)
        val min = DefaultMutableSignal(0L)
        val max = DefaultMutableSignal(10L)
        val result = value.coerceIn(min, max)

        assertEquals(10L, result.value)
    }

    @Test
    fun `coerceAtLeast Long with signal`() {
        val value = DefaultMutableSignal(5L)
        val min = DefaultMutableSignal(10L)
        val result = value.coerceAtLeast(min)

        assertEquals(10L, result.value)
    }

    @Test
    fun `coerceAtMost Long with signal`() {
        val value = DefaultMutableSignal(15L)
        val max = DefaultMutableSignal(10L)
        val result = value.coerceAtMost(max)

        assertEquals(10L, result.value)
    }

    @Test
    fun `gt Long compares signals`() {
        val a = DefaultMutableSignal(10L)
        val b = DefaultMutableSignal(5L)
        val result = a gt b

        assertTrue(result.value)
    }

    @Test
    fun `lt Long compares signals`() {
        val a = DefaultMutableSignal(3L)
        val b = DefaultMutableSignal(5L)
        val result = a lt b

        assertTrue(result.value)
    }

    @Test
    fun `increment Long increases value`() {
        val signal = mutableSignalOf(10L)

        signal.increment()
        assertEquals(11L, signal.value)

        signal.increment(5L)
        assertEquals(16L, signal.value)
    }

    @Test
    fun `decrement Long decreases value`() {
        val signal = mutableSignalOf(10L)

        signal.decrement()
        assertEquals(9L, signal.value)

        signal.decrement(5L)
        assertEquals(4L, signal.value)
    }

    @Test
    fun arithmeticTracksBothInputsAndSupportsConstants() {
        val a = mutableSignalOf(10L)
        val b = mutableSignalOf(3L)
        val variable = listOf(a + b, a - b, a * b, a / b, a % b)
        val constant = listOf(a + 4L, a - 4L, a * 4L, a / 4L, a % 4L)
        val events = mutableListOf<Long>()
        val stop = variable.first().subscribe { events.add(it.getOrThrow()) }

        b.value = 4L
        a.value = 14L
        stop()
        assertEquals(listOf(13L, 14L, 18L), events)
        val expected = listOf(18L, 10L, 56L, 3L, 2L)
        assertEquals(expected, variable.map { it.value })
        assertEquals(expected, constant.map { it.value })
    }

    @Test
    fun divisionAndRemainderRejectZeroAndRecover() {
        val a = mutableSignalOf(11L)
        val b = mutableSignalOf(3L)
        val quotient = a / b
        val remainder = a % b
        assertFailsWith<ArithmeticException> { a / 0L }
        assertFailsWith<ArithmeticException> { a % 0L }
        b.value = 0L
        assertFailsWith<ArithmeticException> { quotient.value }
        assertFailsWith<ArithmeticException> { remainder.value }
        b.value = 2L
        assertEquals(5L, quotient.value)
        assertEquals(1L, remainder.value)
    }

    @Test
    fun unaryOperatorsRespectSignAndResultType() {
        val value = mutableSignalOf(3L)
        val positive = +value
        val negative = -value
        val magnitude = value.abs()
        val sign = value.sign()
        value.value = -3L
        assertEquals(-3L, positive.value)
        assertEquals(3L, negative.value)
        assertEquals(3L, magnitude.value)
        assertEquals(-1, sign.value)
        value.value = 0L
        assertEquals(0, sign.value)
        value.value = Long.MIN_VALUE
        assertEquals(Long.MIN_VALUE, magnitude.value)
        assertEquals(Long.MIN_VALUE, negative.value)
    }

    @Test
    fun comparisonsDistinguishEqualityAndOrdering() {
        val a = mutableSignalOf(5L)
        val b = mutableSignalOf(5L)
        val variable = listOf(a gt b, a gte b, a lt b, a lte b)
        val constant = listOf(a gt 5L, a gte 5L, a lt 5L, a lte 5L)
        val equal = listOf(false, true, false, true)
        assertEquals(equal, variable.map { it.value })
        assertEquals(equal, constant.map { it.value })
        a.value = 6L
        b.value = 7L
        assertEquals(listOf(false, false, true, true), variable.map { it.value })
        assertEquals(listOf(true, true, false, false), constant.map { it.value })
    }

    @Test
    fun boundsCanChangeAndRecoverFromEmptyRange() {
        val value = mutableSignalOf(6L)
        val low = mutableSignalOf(2L)
        val high = mutableSignalOf(5L)
        val bounded = value.coerceIn(low, high)
        val floor = value.coerceAtLeast(low)
        val ceiling = value.coerceAtMost(high)
        assertEquals(5L, bounded.value)
        assertEquals(5L, ceiling.value)
        assertEquals(5L, value.coerceIn(2L, 5L).value)
        assertEquals(5L, value.coerceAtMost(5L).value)
        assertEquals(7L, value.coerceAtLeast(7L).value)
        assertEquals(5L, value.coerceIn(2L..5L).value)
        low.value = 7L
        assertFailsWith<IllegalArgumentException> { bounded.value }
        high.value = 8L
        assertEquals(7L, bounded.value)
        assertEquals(7L, floor.value)
        assertEquals(6L, ceiling.value)
    }

    @Test
    fun bitOperationsUseTheDeclaredWidth() {
        val value = mutableSignalOf(12L)
        assertEquals(2, value.countOneBits().value)
        assertEquals(2, value.countTrailingZeroBits().value)
        assertEquals(Long.SIZE_BITS - 4, value.countLeadingZeroBits().value)
        val mask = mutableSignalOf(4L)
        val dynamic = listOf(value and mask, value or mask, value xor mask)
        mask.value = 10L
        val expected = listOf(8L, 14L, 6L)
        assertEquals(expected, dynamic.map { it.value })
        assertEquals(8L, (value and 10L).value)
        assertEquals(14L, (value or 10L).value)
        assertEquals(6L, (value xor 10L).value)
        assertEquals(value.value.inv(), value.inv().value)
    }

    @Test
    fun shiftsAndRotationsUseIntCounts() {
        val value = mutableSignalOf(12L)
        val count = mutableSignalOf(1)
        val left = value shl count
        val right = value shr count
        count.value = 2
        assertEquals(48L, left.value)
        assertEquals(3L, right.value)
        assertEquals(48L, (value shl 2).value)
        assertEquals(3L, (value shr 2).value)
        assertEquals(48L, value.rotateLeft(2).value)
        assertEquals(3L, value.rotateRight(2).value)
        value.value = Long.MIN_VALUE
        count.value = 1
        assertEquals(Long.MIN_VALUE shr 1, right.value)
        assertEquals(Long.MIN_VALUE ushr 1, (value ushr count).value)
        assertEquals(Long.MIN_VALUE ushr 1, (value ushr 1).value)
    }

    @Test
    fun conversionsTrackTheirInput() {
        val source = mutableSignalOf(1L)
        val asUInt = source.toUInt()
        val asULong = source.toULong()
        val asUByte = source.toUByte()
        val asUShort = source.toUShort()
        source.value = -1L
        assertEquals(source.value.toUInt(), asUInt.value)
        assertEquals(source.value.toULong(), asULong.value)
        assertEquals(source.value.toUByte(), asUByte.value)
        assertEquals(source.value.toUShort(), asUShort.value)
    }
}
