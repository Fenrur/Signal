@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("sizeIntArray")
fun Signal<IntArray>.size(): Signal<Int> = map { it.size }

@JvmName("isEmptyIntArray")
fun Signal<IntArray>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyIntArray")
fun Signal<IntArray>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("indicesIntArray")
fun Signal<IntArray>.indices(): Signal<IntRange> = map { it.indices }

@JvmName("firstOrNullIntArray")
fun Signal<IntArray>.firstOrNull(): Signal<Int?> = map { it.firstOrNull() }

@JvmName("lastOrNullIntArray")
fun Signal<IntArray>.lastOrNull(): Signal<Int?> = map { it.lastOrNull() }

@JvmName("getOrNullIntArray")
fun Signal<IntArray>.getOrNull(index: Int): Signal<Int?> = map { it.getOrNull(index) }

@JvmName("getOrNullIntArray")
fun Signal<IntArray>.getOrNull(index: Signal<Int>): Signal<Int?> =
    combine(this, index) { values, i -> values.getOrNull(i) }

@JvmName("toListIntArray")
fun Signal<IntArray>.toList(): Signal<List<Int>> = map { it.toList() }

@JvmName("toSetIntArray")
fun Signal<IntArray>.toSet(): Signal<Set<Int>> = map { it.toSet() }

@JvmName("contentEqualsIntArray")
fun Signal<IntArray>.contentEquals(other: Signal<IntArray>): Signal<Boolean> =
    combine(this, other) { a, b -> a.contentEquals(b) }

/** Publish a new array without mutating an existing snapshot. */
@JvmName("setIntArray")
operator fun MutableSignal<IntArray>.set(index: Int, value: Int) {
    update { values ->
        if (index !in values.indices) throw IndexOutOfBoundsException("Index $index, size ${values.size}")
        if (values[index] == value) values
        else values.copyOf().also { it[index] = value }
    }
}

@JvmName("sumIntArray")
fun Signal<IntArray>.sum(): Signal<Int> = map { it.sum() }

@JvmName("averageIntArray")
fun Signal<IntArray>.average(): Signal<Double> = map { it.average() }

@JvmName("minOrNullIntArray")
fun Signal<IntArray>.minOrNull(): Signal<Int?> = map { it.minOrNull() }

@JvmName("maxOrNullIntArray")
fun Signal<IntArray>.maxOrNull(): Signal<Int?> = map { it.maxOrNull() }
