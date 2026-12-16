package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BigDecimalExtensionsTest {
    @Test
    fun arithmeticReactsToEitherOperandAndRecoversFromZero() {
        val a = mutableSignalOf(BigDecimal("7"))
        val b = mutableSignalOf(BigDecimal("2"))
        val sum = a + b
        val difference = a - b
        val product = a * b
        val quotient = a / b
        val remainder = a % b
        val seen = mutableListOf<Result<BigDecimal>>()
        quotient.subscribe { seen.add(it) }
        assertEquals(BigDecimal("9"), sum.value)
        assertEquals(BigDecimal("5"), difference.value)
        assertEquals(BigDecimal("14"), product.value)
        assertEquals(BigDecimal("4"), quotient.value)
        assertEquals(BigDecimal.ONE, remainder.value)

        b.value = BigDecimal.ZERO
        assertTrue(seen.last().exceptionOrNull() is ArithmeticException)
        assertFailsWith<ArithmeticException> { remainder.value }
        b.value = BigDecimal("3")
        a.value = BigDecimal("-6")
        assertEquals(BigDecimal("-3"), sum.value)
        assertEquals(BigDecimal("-9"), difference.value)
        assertEquals(BigDecimal("-18"), product.value)
        assertEquals(BigDecimal("-2"), seen.last().getOrThrow())
        assertEquals(BigDecimal.ZERO, remainder.value)
    }

    @Test
    fun boundsAndComparisonTrackChangingValues() {
        val lo = mutableSignalOf(BigDecimal.ZERO)
        val hi = mutableSignalOf(BigDecimal("10"))
        val x = mutableSignalOf(BigDecimal("-2"))
        val bounded = x.coerceIn(lo, hi)
        val atLeast = x.coerceAtLeast(lo)
        val atMost = x.coerceAtMost(hi)
        val above = x gt hi
        val below = x lt lo
        assertEquals(lo.value, bounded.value)
        assertEquals(lo.value, atLeast.value)
        assertEquals(x.value, atMost.value)
        assertTrue(below.value)
        x.value = BigDecimal("12")
        assertTrue(above.value)
        assertEquals(hi.value, bounded.value)
        assertEquals(hi.value, atMost.value)
        assertEquals(x.value, atLeast.value)
        hi.value = BigDecimal("-1")
        assertFailsWith<IllegalArgumentException> { bounded.value }
    }

    @Test
    fun unaryOperationsTrackAtomicModifiers() {
        val x = mutableSignalOf(BigDecimal("-1"))
        val negative = -x
        val magnitude = x.abs()
        val sign = x.signum()
        val square = x.pow(2)
        assertEquals(BigDecimal.ONE, negative.value)
        assertEquals(BigDecimal.ONE, magnitude.value)
        assertEquals(-1, sign.value)
        x.increment()
        assertEquals(0, sign.value)
        x.increment(BigDecimal("4"))
        x.decrement()
        assertEquals(BigDecimal("9"), square.value)
        x.decrement(BigDecimal("5"))
        assertEquals(BigDecimal("2"), magnitude.value)
        assertEquals(BigDecimal("2"), negative.value)
    }

    @Test
    fun scaleAndRoundingAreExplicit() {
        val x = mutableSignalOf(BigDecimal("12.50"))
        val y = mutableSignalOf(BigDecimal("3"))
        val ratio = x.divide(y, 3, RoundingMode.HALF_UP)
        val whole = x.setScale(0, RoundingMode.HALF_UP)
        val exact = x.setScale(1)
        val stripped = x.stripTrailingZeros()
        val formatted = x.toPlainString()
        val digits = x.precision()
        val scale = x.scale()
        assertEquals(BigDecimal("4.167"), ratio.value)
        assertEquals(BigDecimal("13"), whole.value)
        assertEquals(BigDecimal("12.5"), exact.value)
        assertEquals(exact.value, stripped.value)
        assertEquals(4, digits.value)
        assertEquals(2, scale.value)
        assertEquals("12.50", formatted.value)
        x.value = BigDecimal("1E+3")
        assertEquals("1000", formatted.value)
        assertEquals(-3, scale.value)
        assertEquals(1, digits.value)
        x.value = BigDecimal("0.11")
        assertFailsWith<ArithmeticException> { exact.value }
        y.value = BigDecimal("2")
        assertEquals(BigDecimal("0.055"), ratio.value)
    }

    @Test
    fun constantArgumentsRemainReactive() {
        val x = mutableSignalOf(BigDecimal("6"))
        val two = BigDecimal("2")
        val sum = x + two
        val difference = x - two
        val product = x * two
        val quotient = x / two
        val remainder = x % two
        val bounded = x.coerceIn(BigDecimal.ZERO, two)
        val lower = x.coerceAtLeast(two)
        val upper = x.coerceAtMost(two)
        assertEquals(BigDecimal("8"), sum.value)
        assertEquals(BigDecimal("4"), difference.value)
        assertEquals(BigDecimal("12"), product.value)
        assertEquals(BigDecimal("3"), quotient.value)
        assertEquals(BigDecimal.ZERO, remainder.value)
        assertEquals(two, bounded.value)
        assertEquals(two, upper.value)
        assertTrue((x gt two).value)
        x.value = BigDecimal("-1")
        assertTrue((x lt two).value)
        assertEquals(BigDecimal.ONE, sum.value)
        assertEquals(BigDecimal("-3"), difference.value)
        assertEquals(BigDecimal("-2"), product.value)
        assertEquals(BigDecimal.ZERO, quotient.value)
        assertEquals(x.value, remainder.value)
        assertEquals(BigDecimal.ZERO, bounded.value)
        assertEquals(two, lower.value)
        assertEquals(x.value, upper.value)
    }

    @Test
    fun inclusiveBoundsIncludeEquality() {
        val x = mutableSignalOf(BigDecimal.ONE)
        val y = mutableSignalOf(BigDecimal.ONE)
        val atLeast = x gte y
        val atMost = x lte y
        assertTrue(atLeast.value)
        assertTrue(atMost.value)
        assertTrue((x gte BigDecimal.ONE).value)
        assertTrue((x lte BigDecimal.ONE).value)
        y.value = BigDecimal.ZERO
        assertTrue(atLeast.value)
        assertFalse(atMost.value)
    }
}
