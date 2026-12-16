@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("sizeLongArray")
fun Signal<LongArray>.size(): Signal<Int> = map { it.size }

@JvmName("isEmptyLongArray")
fun Signal<LongArray>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyLongArray")
fun Signal<LongArray>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("indicesLongArray")
fun Signal<LongArray>.indices(): Signal<IntRange> = map { it.indices }

@JvmName("firstOrNullLongArray")
fun Signal<LongArray>.firstOrNull(): Signal<Long?> = map { it.firstOrNull() }

@JvmName("lastOrNullLongArray")
fun Signal<LongArray>.lastOrNull(): Signal<Long?> = map { it.lastOrNull() }

@JvmName("getOrNullLongArray")
fun Signal<LongArray>.getOrNull(index: Int): Signal<Long?> = map { it.getOrNull(index) }

@JvmName("getOrNullLongArray")
fun Signal<LongArray>.getOrNull(index: Signal<Int>): Signal<Long?> =
    combine(this, index) { values, i -> values.getOrNull(i) }

@JvmName("toListLongArray")
fun Signal<LongArray>.toList(): Signal<List<Long>> = map { it.toList() }

@JvmName("toSetLongArray")
fun Signal<LongArray>.toSet(): Signal<Set<Long>> = map { it.toSet() }

@JvmName("contentEqualsLongArray")
fun Signal<LongArray>.contentEquals(other: Signal<LongArray>): Signal<Boolean> =
    combine(this, other) { a, b -> a.contentEquals(b) }

/** Publish a new array without mutating an existing snapshot. */
@JvmName("setLongArray")
operator fun MutableSignal<LongArray>.set(index: Int, value: Long) {
    update { values ->
        if (index !in values.indices) throw IndexOutOfBoundsException("Index $index, size ${values.size}")
        if (values[index] == value) values
        else values.copyOf().also { it[index] = value }
    }
}

@JvmName("sumLongArray")
fun Signal<LongArray>.sum(): Signal<Long> = map { it.sum() }

@JvmName("averageLongArray")
fun Signal<LongArray>.average(): Signal<Double> = map { it.average() }

@JvmName("minOrNullLongArray")
fun Signal<LongArray>.minOrNull(): Signal<Long?> = map { it.minOrNull() }

@JvmName("maxOrNullLongArray")
fun Signal<LongArray>.maxOrNull(): Signal<Long?> = map { it.maxOrNull() }
