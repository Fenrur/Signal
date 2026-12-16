@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("sizeFloatArray")
fun Signal<FloatArray>.size(): Signal<Int> = map { it.size }

@JvmName("isEmptyFloatArray")
fun Signal<FloatArray>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyFloatArray")
fun Signal<FloatArray>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("indicesFloatArray")
fun Signal<FloatArray>.indices(): Signal<IntRange> = map { it.indices }

@JvmName("firstOrNullFloatArray")
fun Signal<FloatArray>.firstOrNull(): Signal<Float?> = map { it.firstOrNull() }

@JvmName("lastOrNullFloatArray")
fun Signal<FloatArray>.lastOrNull(): Signal<Float?> = map { it.lastOrNull() }

@JvmName("getOrNullFloatArray")
fun Signal<FloatArray>.getOrNull(index: Int): Signal<Float?> = map { it.getOrNull(index) }

@JvmName("getOrNullFloatArray")
fun Signal<FloatArray>.getOrNull(index: Signal<Int>): Signal<Float?> =
    combine(this, index) { values, i -> values.getOrNull(i) }

@JvmName("toListFloatArray")
fun Signal<FloatArray>.toList(): Signal<List<Float>> = map { it.toList() }

@JvmName("toSetFloatArray")
fun Signal<FloatArray>.toSet(): Signal<Set<Float>> = map { it.toSet() }

@JvmName("contentEqualsFloatArray")
fun Signal<FloatArray>.contentEquals(other: Signal<FloatArray>): Signal<Boolean> =
    combine(this, other) { a, b -> a.contentEquals(b) }

/** Publish a new array without mutating an existing snapshot. */
@JvmName("setFloatArray")
operator fun MutableSignal<FloatArray>.set(index: Int, value: Float) {
    update { values ->
        if (index !in values.indices) throw IndexOutOfBoundsException("Index $index, size ${values.size}")
        if (values[index].toBits() == value.toBits()) values
        else values.copyOf().also { it[index] = value }
    }
}

@JvmName("sumFloatArray")
fun Signal<FloatArray>.sum(): Signal<Float> = map { it.sum() }

@JvmName("averageFloatArray")
fun Signal<FloatArray>.average(): Signal<Double> = map { it.average() }

@JvmName("minOrNullFloatArray")
fun Signal<FloatArray>.minOrNull(): Signal<Float?> = map { it.minOrNull() }

@JvmName("maxOrNullFloatArray")
fun Signal<FloatArray>.maxOrNull(): Signal<Float?> = map { it.maxOrNull() }
