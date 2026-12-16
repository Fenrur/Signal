@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("sizeDoubleArray")
fun Signal<DoubleArray>.size(): Signal<Int> = map { it.size }

@JvmName("isEmptyDoubleArray")
fun Signal<DoubleArray>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyDoubleArray")
fun Signal<DoubleArray>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("indicesDoubleArray")
fun Signal<DoubleArray>.indices(): Signal<IntRange> = map { it.indices }

@JvmName("firstOrNullDoubleArray")
fun Signal<DoubleArray>.firstOrNull(): Signal<Double?> = map { it.firstOrNull() }

@JvmName("lastOrNullDoubleArray")
fun Signal<DoubleArray>.lastOrNull(): Signal<Double?> = map { it.lastOrNull() }

@JvmName("getOrNullDoubleArray")
fun Signal<DoubleArray>.getOrNull(index: Int): Signal<Double?> = map { it.getOrNull(index) }

@JvmName("getOrNullDoubleArray")
fun Signal<DoubleArray>.getOrNull(index: Signal<Int>): Signal<Double?> =
    combine(this, index) { values, i -> values.getOrNull(i) }

@JvmName("toListDoubleArray")
fun Signal<DoubleArray>.toList(): Signal<List<Double>> = map { it.toList() }

@JvmName("toSetDoubleArray")
fun Signal<DoubleArray>.toSet(): Signal<Set<Double>> = map { it.toSet() }

@JvmName("contentEqualsDoubleArray")
fun Signal<DoubleArray>.contentEquals(other: Signal<DoubleArray>): Signal<Boolean> =
    combine(this, other) { a, b -> a.contentEquals(b) }

/** Publish a new array without mutating an existing snapshot. */
@JvmName("setDoubleArray")
operator fun MutableSignal<DoubleArray>.set(index: Int, value: Double) {
    update { values ->
        if (index !in values.indices) throw IndexOutOfBoundsException("Index $index, size ${values.size}")
        if (values[index].toBits() == value.toBits()) values
        else values.copyOf().also { it[index] = value }
    }
}

@JvmName("sumDoubleArray")
fun Signal<DoubleArray>.sum(): Signal<Double> = map { it.sum() }

@JvmName("averageDoubleArray")
fun Signal<DoubleArray>.average(): Signal<Double> = map { it.average() }

@JvmName("minOrNullDoubleArray")
fun Signal<DoubleArray>.minOrNull(): Signal<Double?> = map { it.minOrNull() }

@JvmName("maxOrNullDoubleArray")
fun Signal<DoubleArray>.maxOrNull(): Signal<Double?> = map { it.maxOrNull() }
