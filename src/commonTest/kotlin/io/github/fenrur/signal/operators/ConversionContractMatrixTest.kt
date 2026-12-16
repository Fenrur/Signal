package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.Test
import kotlin.test.assertEquals

class ConversionContractMatrixTest {
    private fun <T> conversions(
        inputs: List<T>,
        expected: (T) -> List<Any>,
        convert: (Signal<T>) -> List<Signal<*>>
    ) {
        val source = mutableSignalOf(inputs.first())
        val converted = convert(source)
        for (input in inputs) {
            source.value = input
            assertEquals(expected(input), converted.map { it.value }, "Conversions of $input")
        }
    }

    @Test
    fun signedAndFloatingPointConversions() {
        conversions<Number>(
            listOf(Byte.MIN_VALUE, Short.MAX_VALUE, Int.MIN_VALUE, Long.MAX_VALUE, -1.5f, Double.POSITIVE_INFINITY, Double.NaN),
            { listOf(it.toByte(), it.toShort(), it.toInt(), it.toLong(), it.toFloat(), it.toDouble()) },
            { listOf(it.toByte(), it.toShort(), it.toInt(), it.toLong(), it.toFloat(), it.toDouble()) }
        )
        conversions(
            listOf(Float.NEGATIVE_INFINITY, -0f, 0f, 1.5f, Float.MAX_VALUE, Float.POSITIVE_INFINITY, Float.NaN),
            { listOf(it.toBits(), it.toUInt(), it.toULong(), it.isFinite(), it.isInfinite(), it.isNaN()) },
            { listOf(it.toBits(), it.toUInt(), it.toULong(), it.isFinite(), it.isInfinite(), it.isNaN()) }
        )
        conversions(
            listOf(Double.NEGATIVE_INFINITY, -0.0, 0.0, 1.5, Double.MAX_VALUE, Double.POSITIVE_INFINITY, Double.NaN),
            { listOf(it.toBits(), it.toUInt(), it.toULong(), it.isFinite(), it.isInfinite(), it.isNaN()) },
            { listOf(it.toBits(), it.toUInt(), it.toULong(), it.isFinite(), it.isInfinite(), it.isNaN()) }
        )
    }

    @Test
    fun signedToUnsigned() {
        conversions<Byte>(
            listOf(Byte.MIN_VALUE, -1, 0, 1, Byte.MAX_VALUE),
            { listOf(it.toUByte(), it.toUShort(), it.toUInt(), it.toULong()) },
            { listOf(it.toUByte(), it.toUShort(), it.toUInt(), it.toULong()) }
        )
        conversions<Short>(
            listOf(Short.MIN_VALUE, -1, 0, 1, Short.MAX_VALUE),
            { listOf(it.toUByte(), it.toUShort(), it.toUInt(), it.toULong()) },
            { listOf(it.toUByte(), it.toUShort(), it.toUInt(), it.toULong()) }
        )
        conversions<Int>(
            listOf(Int.MIN_VALUE, -1, 0, 1, Int.MAX_VALUE),
            { listOf(it.toUByte(), it.toUShort(), it.toUInt(), it.toULong()) },
            { listOf(it.toUByte(), it.toUShort(), it.toUInt(), it.toULong()) }
        )
        conversions<Long>(
            listOf(Long.MIN_VALUE, -1, 0, 1, Long.MAX_VALUE),
            { listOf(it.toUByte(), it.toUShort(), it.toUInt(), it.toULong()) },
            { listOf(it.toUByte(), it.toUShort(), it.toUInt(), it.toULong()) }
        )
    }

    @Test
    fun unsignedToSignedAndFloatingPoint() {
        conversions<UByte>(
            listOf(0u, 1u, UByte.MAX_VALUE),
            { listOf(it.toByte(), it.toShort(), it.toInt(), it.toLong(), it.toFloat(), it.toDouble()) },
            { listOf(it.toByte(), it.toShort(), it.toInt(), it.toLong(), it.toFloat(), it.toDouble()) }
        )
        conversions<UShort>(
            listOf(0u, 1u, UShort.MAX_VALUE),
            { listOf(it.toByte(), it.toShort(), it.toInt(), it.toLong(), it.toFloat(), it.toDouble()) },
            { listOf(it.toByte(), it.toShort(), it.toInt(), it.toLong(), it.toFloat(), it.toDouble()) }
        )
        conversions<UInt>(
            listOf(0u, 1u, UInt.MAX_VALUE),
            { listOf(it.toByte(), it.toShort(), it.toInt(), it.toLong(), it.toFloat(), it.toDouble()) },
            { listOf(it.toByte(), it.toShort(), it.toInt(), it.toLong(), it.toFloat(), it.toDouble()) }
        )
        conversions<ULong>(
            listOf(0u, 1u, ULong.MAX_VALUE),
            { listOf(it.toByte(), it.toShort(), it.toInt(), it.toLong(), it.toFloat(), it.toDouble()) },
            { listOf(it.toByte(), it.toShort(), it.toInt(), it.toLong(), it.toFloat(), it.toDouble()) }
        )
    }
}
