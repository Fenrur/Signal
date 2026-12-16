package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class NumberExtensionsTest {

    @Test
    fun conversionsFollowChangesInRuntimeNumberType() {
        val source = mutableSignalOf<Number>(-7.75)
        val byte = source.toByte()
        val short = source.toShort()
        val int = source.toInt()
        val long = source.toLong()
        val float = source.toFloat()
        val double = source.toDouble()
        assertEquals((-7).toByte(), byte.value)
        assertEquals((-7).toShort(), short.value)
        assertEquals(-7, int.value)
        assertEquals(-7L, long.value)
        assertEquals(-7.75f, float.value)
        assertEquals(-7.75, double.value)

        source.value = 257L
        assertEquals(1.toByte(), byte.value)
        assertEquals(257.toShort(), short.value)
        assertEquals(257, int.value)
        assertEquals(257L, long.value)
        assertEquals(257f, float.value)
        assertEquals(257.0, double.value)
    }

    @Test
    fun signedSignalsInheritNumberConversions() {
        val source = mutableSignalOf(2)
        val converted = source.toDouble()
        source.value = 9
        assertEquals(9.0, converted.value)
    }
}
