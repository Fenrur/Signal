package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class ArrayContractMatrixTest {
    private fun <A : Any, T> checkArray(
        original: A,
        contents: (A) -> List<T>,
        read: (Signal<A>, Signal<Int>) -> Signal<T?>,
        write: (MutableSignal<A>, Int, T) -> Unit
    ) {
        val expected = contents(original)
        val array = mutableSignalOf(original)
        val index = mutableSignalOf(0)
        val item = read(array, index)
        val snapshots = mutableListOf<List<T>>()
        array.subscribe { snapshots.add(contents(it.getOrThrow())) }

        for (i in -1..expected.size) {
            index.value = i
            assertEquals(expected.getOrNull(i), item.value, "Index $i of $expected")
            if (i in expected.indices) {
                write(array, i, expected[i])
            } else {
                assertFailsWith<IndexOutOfBoundsException> { write(array, i, expected.first()) }
            }
            assertSame(original, array.value, "Unchanged array at index $i of $expected")
        }

        index.value = 0
        write(array, 0, expected[1])
        assertEquals(expected[1], item.value)
        assertNotSame(original, array.value)
        assertEquals(expected, contents(original), "The old snapshot was mutated")
        val changed = expected.toMutableList().apply { set(0, expected[1]) }
        assertEquals(listOf(expected, changed), snapshots)
    }

    @Test
    fun equalObjectsAndNullsKeepTheOriginalSnapshot() {
        data class Item(val id: Int)

        val first = Item(1)
        val original = arrayOf(first, null)
        val array = mutableSignalOf(original)
        array[0] = Item(1)
        array[1] = null
        assertSame(original, array.value)
        assertSame(first, array.value[0])

        array[0] = null
        assertEquals(listOf<Item?>(null, null), array.value.toList())
        assertSame(first, original[0])
    }

    @Test
    fun retriedWriteChecksTheNewSnapshotBeforeAccess() {
        val original = intArrayOf(1, 2)
        val shorter = intArrayOf(3)
        val source = mutableSignalOf(original)
        val retrying = object : MutableSignal<IntArray> by source {
            override fun update(transform: (IntArray) -> IntArray) {
                // Simulate losing a compare-and-set to a concurrent resize.
                transform(original)
                source.value = shorter
                source.update(transform)
            }
        }

        assertFailsWith<IndexOutOfBoundsException> { retrying[1] = 4 }
        assertEquals(listOf(1, 2), original.toList())
        assertSame(shorter, source.value)
    }

    @Test
    fun objectAndPrimitiveArraySnapshots() {
        checkArray(arrayOf("a", "b"), { it.toList() }, { a, i -> a.getOrNull(i) }, { a, i, v -> a[i] = v })
        checkArray(
            booleanArrayOf(true, false), BooleanArray::toList,
            Signal<BooleanArray>::getOrNull, MutableSignal<BooleanArray>::set
        )
        checkArray(
            charArrayOf(Char.MIN_VALUE, Char.MAX_VALUE), CharArray::toList,
            Signal<CharArray>::getOrNull, MutableSignal<CharArray>::set
        )
        checkArray(
            byteArrayOf(Byte.MIN_VALUE, Byte.MAX_VALUE), ByteArray::toList,
            Signal<ByteArray>::getOrNull, MutableSignal<ByteArray>::set
        )
        checkArray(
            shortArrayOf(Short.MIN_VALUE, Short.MAX_VALUE), ShortArray::toList,
            Signal<ShortArray>::getOrNull, MutableSignal<ShortArray>::set
        )
        checkArray(
            intArrayOf(Int.MIN_VALUE, Int.MAX_VALUE), IntArray::toList,
            Signal<IntArray>::getOrNull, MutableSignal<IntArray>::set
        )
        checkArray(
            longArrayOf(Long.MIN_VALUE, Long.MAX_VALUE), LongArray::toList,
            Signal<LongArray>::getOrNull, MutableSignal<LongArray>::set
        )
        checkArray(
            floatArrayOf(0f, -0f, Float.NaN), FloatArray::toList,
            Signal<FloatArray>::getOrNull, MutableSignal<FloatArray>::set
        )
        checkArray(
            doubleArrayOf(0.0, -0.0, Double.NaN), DoubleArray::toList,
            Signal<DoubleArray>::getOrNull, MutableSignal<DoubleArray>::set
        )
    }
}
