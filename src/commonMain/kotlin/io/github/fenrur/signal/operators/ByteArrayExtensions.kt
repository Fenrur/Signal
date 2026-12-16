@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("sizeByteArray")
fun Signal<ByteArray>.size(): Signal<Int> = map { it.size }

@JvmName("isEmptyByteArray")
fun Signal<ByteArray>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyByteArray")
fun Signal<ByteArray>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("indicesByteArray")
fun Signal<ByteArray>.indices(): Signal<IntRange> = map { it.indices }

@JvmName("firstOrNullByteArray")
fun Signal<ByteArray>.firstOrNull(): Signal<Byte?> = map { it.firstOrNull() }

@JvmName("lastOrNullByteArray")
fun Signal<ByteArray>.lastOrNull(): Signal<Byte?> = map { it.lastOrNull() }

@JvmName("getOrNullByteArray")
fun Signal<ByteArray>.getOrNull(index: Int): Signal<Byte?> = map { it.getOrNull(index) }

@JvmName("getOrNullByteArray")
fun Signal<ByteArray>.getOrNull(index: Signal<Int>): Signal<Byte?> =
    combine(this, index) { values, i -> values.getOrNull(i) }

@JvmName("toListByteArray")
fun Signal<ByteArray>.toList(): Signal<List<Byte>> = map { it.toList() }

@JvmName("toSetByteArray")
fun Signal<ByteArray>.toSet(): Signal<Set<Byte>> = map { it.toSet() }

@JvmName("contentEqualsByteArray")
fun Signal<ByteArray>.contentEquals(other: Signal<ByteArray>): Signal<Boolean> =
    combine(this, other) { a, b -> a.contentEquals(b) }

/** Publish a new array without mutating an existing snapshot. */
@JvmName("setByteArray")
operator fun MutableSignal<ByteArray>.set(index: Int, value: Byte) {
    update { values ->
        if (index !in values.indices) throw IndexOutOfBoundsException("Index $index, size ${values.size}")
        if (values[index] == value) values
        else values.copyOf().also { it[index] = value }
    }
}

@JvmName("sumByteArray")
fun Signal<ByteArray>.sum(): Signal<Int> = map { it.sum() }

@JvmName("averageByteArray")
fun Signal<ByteArray>.average(): Signal<Double> = map { it.average() }

@JvmName("minOrNullByteArray")
fun Signal<ByteArray>.minOrNull(): Signal<Byte?> = map { it.minOrNull() }

@JvmName("maxOrNullByteArray")
fun Signal<ByteArray>.maxOrNull(): Signal<Byte?> = map { it.maxOrNull() }

fun Signal<ByteArray>.decodeToString(): Signal<String> = map { it.decodeToString() }
