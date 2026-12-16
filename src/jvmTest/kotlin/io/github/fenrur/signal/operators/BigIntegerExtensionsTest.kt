package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.math.BigDecimal
import java.math.BigInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BigIntegerExtensionsTest {
    @Test
    fun arithmeticReactsToEitherOperandAndRecoversFromZero() {
        val a = mutableSignalOf(BigInteger("7"))
        val b = mutableSignalOf(BigInteger("2"))
        val sum = a + b
        val difference = a - b
        val product = a * b
        val quotient = a / b
        val remainder = a % b
        val seen = mutableListOf<Result<BigInteger>>()
        quotient.subscribe { seen.add(it) }
        assertEquals(BigInteger("9"), sum.value)
        assertEquals(BigInteger("5"), difference.value)
        assertEquals(BigInteger("14"), product.value)
        assertEquals(BigInteger("3"), quotient.value)
        assertEquals(BigInteger.ONE, remainder.value)

        b.value = BigInteger.ZERO
        assertTrue(seen.last().exceptionOrNull() is ArithmeticException)
        assertFailsWith<ArithmeticException> { remainder.value }
        b.value = BigInteger("3")
        a.value = BigInteger("-6")
        assertEquals(BigInteger("-3"), sum.value)
        assertEquals(BigInteger("-9"), difference.value)
        assertEquals(BigInteger("-18"), product.value)
        assertEquals(BigInteger("-2"), seen.last().getOrThrow())
        assertEquals(BigInteger.ZERO, remainder.value)
    }

    @Test
    fun boundsAndComparisonTrackChangingValues() {
        val lo = mutableSignalOf(BigInteger.ZERO)
        val hi = mutableSignalOf(BigInteger("10"))
        val x = mutableSignalOf(BigInteger("-2"))
        val bounded = x.coerceIn(lo, hi)
        val atLeast = x.coerceAtLeast(lo)
        val atMost = x.coerceAtMost(hi)
        val above = x gt hi
        val below = x lt lo
        assertEquals(lo.value, bounded.value)
        assertEquals(lo.value, atLeast.value)
        assertEquals(x.value, atMost.value)
        assertTrue(below.value)
        x.value = BigInteger("12")
        assertTrue(above.value)
        assertEquals(hi.value, bounded.value)
        assertEquals(hi.value, atMost.value)
        assertEquals(x.value, atLeast.value)
        hi.value = BigInteger("-1")
        assertFailsWith<IllegalArgumentException> { bounded.value }
    }

    @Test
    fun unaryOperationsTrackAtomicModifiers() {
        val x = mutableSignalOf(BigInteger("-1"))
        val negative = -x
        val magnitude = x.abs()
        val sign = x.signum()
        val square = x.pow(2)
        assertEquals(BigInteger.ONE, negative.value)
        assertEquals(BigInteger.ONE, magnitude.value)
        assertEquals(-1, sign.value)
        x.increment()
        assertEquals(0, sign.value)
        x.increment(BigInteger("4"))
        x.decrement()
        assertEquals(BigInteger("9"), square.value)
        x.decrement(BigInteger("5"))
        assertEquals(BigInteger("2"), magnitude.value)
        assertEquals(BigInteger("2"), negative.value)
    }

    @Test
    fun handlesNumbersBeyondLongRangeWithoutRounding() {
        val x = mutableSignalOf(BigInteger.ONE.shiftLeft(128))
        val y = mutableSignalOf(BigInteger("12"))
        val commonFactor = x.gcd(y)
        val bits = x.bitLength()
        val decimal = x.toBigDecimal()
        assertEquals(BigInteger("4"), commonFactor.value)
        assertEquals(129, bits.value)
        assertEquals(BigDecimal(x.value), decimal.value)
        y.value = BigInteger.ZERO
        assertEquals(x.value, commonFactor.value)
        x.value = BigInteger.ZERO
        assertEquals(BigInteger.ZERO, commonFactor.value)
        assertEquals(0, bits.value)
        assertEquals(BigDecimal.ZERO, decimal.value)
    }

    @Test
    fun constantArgumentsRemainReactive() {
        val x = mutableSignalOf(BigInteger("6"))
        val two = BigInteger("2")
        val sum = x + two
        val difference = x - two
        val product = x * two
        val quotient = x / two
        val remainder = x % two
        val bounded = x.coerceIn(BigInteger.ZERO, two)
        val lower = x.coerceAtLeast(two)
        val upper = x.coerceAtMost(two)
        assertEquals(BigInteger("8"), sum.value)
        assertEquals(BigInteger("4"), difference.value)
        assertEquals(BigInteger("12"), product.value)
        assertEquals(BigInteger("3"), quotient.value)
        assertEquals(BigInteger.ZERO, remainder.value)
        assertEquals(two, bounded.value)
        assertEquals(two, upper.value)
        assertTrue((x gt two).value)
        x.value = BigInteger("-1")
        assertTrue((x lt two).value)
        assertEquals(BigInteger.ONE, sum.value)
        assertEquals(BigInteger("-3"), difference.value)
        assertEquals(BigInteger("-2"), product.value)
        assertEquals(BigInteger.ZERO, quotient.value)
        assertEquals(x.value, remainder.value)
        assertEquals(BigInteger.ZERO, bounded.value)
        assertEquals(two, lower.value)
        assertEquals(x.value, upper.value)
    }

    @Test
    fun inclusiveBoundsIncludeEquality() {
        val x = mutableSignalOf(BigInteger.ONE)
        val y = mutableSignalOf(BigInteger.ONE)
        val atLeast = x gte y
        val atMost = x lte y
        assertTrue(atLeast.value)
        assertTrue(atMost.value)
        assertTrue((x gte BigInteger.ONE).value)
        assertTrue((x lte BigInteger.ONE).value)
        y.value = BigInteger.ZERO
        assertTrue(atLeast.value)
        assertFalse(atMost.value)
    }

    @Test
    fun bitwiseOperationsUseUnboundedSignedIntegers() {
        val x = mutableSignalOf(BigInteger("5"))
        val mask = mutableSignalOf(BigInteger("3"))
        val shift = mutableSignalOf(2)
        val and = x and mask
        val or = x or mask
        val xor = x xor mask
        val left = x shl shift
        val right = x shr shift
        assertEquals(BigInteger.ONE, and.value)
        assertEquals(BigInteger("7"), or.value)
        assertEquals(BigInteger("6"), xor.value)
        assertEquals(BigInteger("20"), left.value)
        assertEquals(BigInteger.ONE, right.value)
        assertEquals(BigInteger("-6"), x.inv().value)
        mask.value = BigInteger.ONE
        shift.value = 128
        assertEquals((x and BigInteger.ONE).value, and.value)
        assertEquals((x or BigInteger.ONE).value, or.value)
        assertEquals((x xor BigInteger.ONE).value, xor.value)
        assertEquals((x shl 128).value, left.value)
        assertEquals((x shr 128).value, right.value)
        assertEquals(BigInteger.ZERO, right.value)
    }
}
