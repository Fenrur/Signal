package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class ArithmeticContractMatrixTest {
    // Generate the Cartesian product of operands for each overload. Keep a single
    // subscription alive across inputs to check transitions into and out of failure.
    private class Matrix<T : Any, R>(val values: List<T>, val integerZero: T? = null) {
        fun check(
            symbol: String,
            expected: (T, T) -> R,
            constant: (Signal<T>, T) -> Signal<R>,
            reactive: (Signal<T>, Signal<T>) -> Signal<R>
        ) {
            val left = mutableSignalOf(values.first())
            val right = mutableSignalOf(values.last())
            val result = reactive(left, right)
            var seen: Result<R>? = null
            val stop = result.subscribe { seen = it }
            for (a in values) {
                left.value = a
                for (b in values) {
                    right.value = b
                    val case = "$a $symbol $b"
                    if (b == integerZero && (symbol == "/" || symbol == "%")) {
                        assertIs<ArithmeticException>(seen?.exceptionOrNull(), case)
                        assertFailsWith<ArithmeticException>(case) { constant(left, b).value }
                        assertFailsWith<ArithmeticException>(case) { result.value }
                    } else {
                        val value = expected(a, b)
                        assertEquals(value, seen?.getOrThrow(), "Subscription $case")
                        assertEquals(value, constant(left, b).value, "Constant $case")
                        assertEquals(value, result.value, "Reactive $case")
                    }
                }
            }
            stop()
        }
    }

    @Test
    fun byteArithmetic() {
        val matrix = Matrix<Byte, Int>(listOf(Byte.MIN_VALUE, -1, 0, 1, Byte.MAX_VALUE), 0)
        matrix.check("+", Byte::plus, Signal<Byte>::plus, Signal<Byte>::plus)
        matrix.check("-", Byte::minus, Signal<Byte>::minus, Signal<Byte>::minus)
        matrix.check("*", Byte::times, Signal<Byte>::times, Signal<Byte>::times)
        matrix.check("/", Byte::div, Signal<Byte>::div, Signal<Byte>::div)
        matrix.check("%", Byte::rem, Signal<Byte>::rem, Signal<Byte>::rem)
    }

    @Test
    fun shortArithmetic() {
        val matrix = Matrix<Short, Int>(listOf(Short.MIN_VALUE, -1, 0, 1, Short.MAX_VALUE), 0)
        matrix.check("+", Short::plus, Signal<Short>::plus, Signal<Short>::plus)
        matrix.check("-", Short::minus, Signal<Short>::minus, Signal<Short>::minus)
        matrix.check("*", Short::times, Signal<Short>::times, Signal<Short>::times)
        matrix.check("/", Short::div, Signal<Short>::div, Signal<Short>::div)
        matrix.check("%", Short::rem, Signal<Short>::rem, Signal<Short>::rem)
    }

    @Test
    fun intArithmetic() {
        val matrix = Matrix<Int, Int>(listOf(Int.MIN_VALUE, -1, 0, 1, Int.MAX_VALUE), 0)
        matrix.check("+", Int::plus, Signal<Int>::plus, Signal<Int>::plus)
        matrix.check("-", Int::minus, Signal<Int>::minus, Signal<Int>::minus)
        matrix.check("*", Int::times, Signal<Int>::times, Signal<Int>::times)
        matrix.check("/", Int::div, Signal<Int>::div, Signal<Int>::div)
        matrix.check("%", Int::rem, Signal<Int>::rem, Signal<Int>::rem)
    }

    @Test
    fun longArithmetic() {
        val matrix = Matrix<Long, Long>(listOf(Long.MIN_VALUE, -1, 0, 1, Long.MAX_VALUE), 0)
        matrix.check("+", Long::plus, Signal<Long>::plus, Signal<Long>::plus)
        matrix.check("-", Long::minus, Signal<Long>::minus, Signal<Long>::minus)
        matrix.check("*", Long::times, Signal<Long>::times, Signal<Long>::times)
        matrix.check("/", Long::div, Signal<Long>::div, Signal<Long>::div)
        matrix.check("%", Long::rem, Signal<Long>::rem, Signal<Long>::rem)
    }

    @Test
    fun uByteArithmetic() {
        val matrix = Matrix<UByte, UInt>(listOf(0u, 1u, 2u, UByte.MAX_VALUE), 0u)
        matrix.check("+", UByte::plus, Signal<UByte>::plus, Signal<UByte>::plus)
        matrix.check("-", UByte::minus, Signal<UByte>::minus, Signal<UByte>::minus)
        matrix.check("*", UByte::times, Signal<UByte>::times, Signal<UByte>::times)
        matrix.check("/", UByte::div, Signal<UByte>::div, Signal<UByte>::div)
        matrix.check("%", UByte::rem, Signal<UByte>::rem, Signal<UByte>::rem)
    }

    @Test
    fun uShortArithmetic() {
        val matrix = Matrix<UShort, UInt>(listOf(0u, 1u, 2u, UShort.MAX_VALUE), 0u)
        matrix.check("+", UShort::plus, Signal<UShort>::plus, Signal<UShort>::plus)
        matrix.check("-", UShort::minus, Signal<UShort>::minus, Signal<UShort>::minus)
        matrix.check("*", UShort::times, Signal<UShort>::times, Signal<UShort>::times)
        matrix.check("/", UShort::div, Signal<UShort>::div, Signal<UShort>::div)
        matrix.check("%", UShort::rem, Signal<UShort>::rem, Signal<UShort>::rem)
    }

    @Test
    fun uIntArithmetic() {
        val matrix = Matrix<UInt, UInt>(listOf(0u, 1u, 2u, UInt.MAX_VALUE), 0u)
        matrix.check("+", UInt::plus, Signal<UInt>::plus, Signal<UInt>::plus)
        matrix.check("-", UInt::minus, Signal<UInt>::minus, Signal<UInt>::minus)
        matrix.check("*", UInt::times, Signal<UInt>::times, Signal<UInt>::times)
        matrix.check("/", UInt::div, Signal<UInt>::div, Signal<UInt>::div)
        matrix.check("%", UInt::rem, Signal<UInt>::rem, Signal<UInt>::rem)
    }

    @Test
    fun uLongArithmetic() {
        val matrix = Matrix<ULong, ULong>(listOf(0u, 1u, 2u, ULong.MAX_VALUE), 0u)
        matrix.check("+", ULong::plus, Signal<ULong>::plus, Signal<ULong>::plus)
        matrix.check("-", ULong::minus, Signal<ULong>::minus, Signal<ULong>::minus)
        matrix.check("*", ULong::times, Signal<ULong>::times, Signal<ULong>::times)
        matrix.check("/", ULong::div, Signal<ULong>::div, Signal<ULong>::div)
        matrix.check("%", ULong::rem, Signal<ULong>::rem, Signal<ULong>::rem)
    }

    @Test
    fun floatArithmetic() {
        val matrix = Matrix<Float, Float>(
            listOf(Float.NEGATIVE_INFINITY, -1f, -0f, 0f, 1f, Float.MAX_VALUE, Float.POSITIVE_INFINITY, Float.NaN)
        )
        matrix.check("+", Float::plus, Signal<Float>::plus, Signal<Float>::plus)
        matrix.check("-", Float::minus, Signal<Float>::minus, Signal<Float>::minus)
        matrix.check("*", Float::times, Signal<Float>::times, Signal<Float>::times)
        matrix.check("/", Float::div, Signal<Float>::div, Signal<Float>::div)
        matrix.check("%", Float::rem, Signal<Float>::rem, Signal<Float>::rem)
    }

    @Test
    fun doubleArithmetic() {
        val matrix = Matrix<Double, Double>(
            listOf(Double.NEGATIVE_INFINITY, -1.0, -0.0, 0.0, 1.0, Double.MAX_VALUE, Double.POSITIVE_INFINITY, Double.NaN)
        )
        matrix.check("+", Double::plus, Signal<Double>::plus, Signal<Double>::plus)
        matrix.check("-", Double::minus, Signal<Double>::minus, Signal<Double>::minus)
        matrix.check("*", Double::times, Signal<Double>::times, Signal<Double>::times)
        matrix.check("/", Double::div, Signal<Double>::div, Signal<Double>::div)
        matrix.check("%", Double::rem, Signal<Double>::rem, Signal<Double>::rem)
    }
}
