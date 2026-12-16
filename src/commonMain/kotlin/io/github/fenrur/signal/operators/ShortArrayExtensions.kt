@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("sizeShortArray")
fun Signal<ShortArray>.size(): Signal<Int> = map { it.size }

@JvmName("isEmptyShortArray")
fun Signal<ShortArray>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyShortArray")
fun Signal<ShortArray>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("indicesShortArray")
fun Signal<ShortArray>.indices(): Signal<IntRange> = map { it.indices }

@JvmName("firstOrNullShortArray")
fun Signal<ShortArray>.firstOrNull(): Signal<Short?> = map { it.firstOrNull() }

@JvmName("lastOrNullShortArray")
fun Signal<ShortArray>.lastOrNull(): Signal<Short?> = map { it.lastOrNull() }

@JvmName("getOrNullShortArray")
fun Signal<ShortArray>.getOrNull(index: Int): Signal<Short?> = map { it.getOrNull(index) }

@JvmName("getOrNullShortArray")
fun Signal<ShortArray>.getOrNull(index: Signal<Int>): Signal<Short?> =
    combine(this, index) { values, i -> values.getOrNull(i) }

@JvmName("toListShortArray")
fun Signal<ShortArray>.toList(): Signal<List<Short>> = map { it.toList() }

@JvmName("toSetShortArray")
fun Signal<ShortArray>.toSet(): Signal<Set<Short>> = map { it.toSet() }

@JvmName("contentEqualsShortArray")
fun Signal<ShortArray>.contentEquals(other: Signal<ShortArray>): Signal<Boolean> =
    combine(this, other) { a, b -> a.contentEquals(b) }

/** Publish a new array without mutating an existing snapshot. */
@JvmName("setShortArray")
operator fun MutableSignal<ShortArray>.set(index: Int, value: Short) {
    update { values ->
        if (index !in values.indices) throw IndexOutOfBoundsException("Index $index, size ${values.size}")
        if (values[index] == value) values
        else values.copyOf().also { it[index] = value }
    }
}

@JvmName("sumShortArray")
fun Signal<ShortArray>.sum(): Signal<Int> = map { it.sum() }

@JvmName("averageShortArray")
fun Signal<ShortArray>.average(): Signal<Double> = map { it.average() }

@JvmName("minOrNullShortArray")
fun Signal<ShortArray>.minOrNull(): Signal<Short?> = map { it.minOrNull() }

@JvmName("maxOrNullShortArray")
fun Signal<ShortArray>.maxOrNull(): Signal<Short?> = map { it.maxOrNull() }
