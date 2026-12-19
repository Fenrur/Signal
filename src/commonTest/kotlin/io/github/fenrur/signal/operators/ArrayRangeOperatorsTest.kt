package io.github.fenrur.signal.operators

import io.github.fenrur.signal.*
import kotlin.test.*

class ArrayRangeOperatorsTest {
    private fun <A, T> replace(
        first: A, next: T,
        items: (Signal<A>) -> Signal<List<T>>,
        set: (MutableSignal<A>, Int, T) -> Unit
    ) {
        val source = mutableSignalOf(first)
        val asList = items(source)
        val seen = mutableListOf<List<T>>()
        val cancel = asList.subscribe { seen += it.getOrThrow() }
        val original = asList.value
        set(source, 0, next)
        val copy = source.value
        val expected = listOf(next) + original.drop(1)
        assertEquals(expected, asList.value)
        assertNotSame(first, copy)
        set(source, 0, next)
        assertSame(copy, source.value)
        assertFailsWith<IndexOutOfBoundsException> { set(source, original.size, next) }
        assertSame(copy, source.value)
        cancel()
        assertEquals(listOf(original, expected), seen)
        assertEquals(original, items(signalOf(first)).value)
    }

    @Test fun nullableArray() = replace(arrayOf<String?>("test", "b"), null, { it.toList() }) { a, i, v -> a[i] = v }
    @Test fun booleanArray() = replace(booleanArrayOf(true, true), false, { it.toList() }) { a, i, v -> a[i] = v }
    @Test fun byteArray() = replace(byteArrayOf(1, 2), Byte.MIN_VALUE, { it.toList() }) { a, i, v -> a[i] = v }
    @Test fun charArray() = replace(charArrayOf('a', 'b'), 'λ', { it.toList() }) { a, i, v -> a[i] = v }
    @Test fun shortArray() = replace(shortArrayOf(1, 2), Short.MIN_VALUE, { it.toList() }) { a, i, v -> a[i] = v }
    @Test fun intArray() = replace(intArrayOf(1, 2), Int.MIN_VALUE, { it.toList() }) { a, i, v -> a[i] = v }
    @Test fun longArray() = replace(longArrayOf(1L, 2L), Long.MIN_VALUE, { it.toList() }) { a, i, v -> a[i] = v }
    @Test fun floatArray() = replace(floatArrayOf(0f, 2f), -0f, { it.toList() }) { a, i, v -> a[i] = v }
    @Test fun doubleArray() = replace(doubleArrayOf(0.0, 2.0), Double.NaN, { it.toList() }) { a, i, v -> a[i] = v }

    @Test fun integerRangesAtBoundaries() {
        verifySeries(listOf(3..1, 0..0, Int.MIN_VALUE..Int.MAX_VALUE), { it.contains(signalOf(0)) }, { 0 in it })
        verifySeries(listOf(3L..1L, 0L..0L, Long.MIN_VALUE..Long.MAX_VALUE), { it.contains(0L) }, { 0L in it })
    }

    @Test fun unsignedRangesAtBoundaries() {
        verifySeries(listOf(1u..0u, 0u..1u, 0u..UInt.MAX_VALUE), { it.contains(UInt.MAX_VALUE) }, { UInt.MAX_VALUE in it })
        verifySeries(listOf(1uL..0uL, 0uL..ULong.MAX_VALUE), { it.contains(signalOf(ULong.MAX_VALUE)) }, { ULong.MAX_VALUE in it })
    }

    @Test fun reverseAndStepOnEmptyAndUnevenCharacterRanges() {
        val ranges = listOf('z'..'a', 'a'..'f', 'z'..'z')
        verifySeries(ranges, { it.reversed().toList() }, { it.reversed().toList() })
        verifySeries(ranges, { (it step 2).toList() }, { (it step 2).toList() })
    }

    @Test fun comparableBoundsFollowBothEndpoints() {
        verifySeries(listOf<ClosedRange<String>>("a".."b", "a".."z", "z".."z"),
            { it.clamp(signalOf("m")) }, { "m".coerceIn(it) })
    }
}
