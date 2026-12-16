@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("sizeBooleanArray")
fun Signal<BooleanArray>.size(): Signal<Int> = map { it.size }

@JvmName("isEmptyBooleanArray")
fun Signal<BooleanArray>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyBooleanArray")
fun Signal<BooleanArray>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("indicesBooleanArray")
fun Signal<BooleanArray>.indices(): Signal<IntRange> = map { it.indices }

@JvmName("firstOrNullBooleanArray")
fun Signal<BooleanArray>.firstOrNull(): Signal<Boolean?> = map { it.firstOrNull() }

@JvmName("lastOrNullBooleanArray")
fun Signal<BooleanArray>.lastOrNull(): Signal<Boolean?> = map { it.lastOrNull() }

@JvmName("getOrNullBooleanArray")
fun Signal<BooleanArray>.getOrNull(index: Int): Signal<Boolean?> = map { it.getOrNull(index) }

@JvmName("getOrNullBooleanArray")
fun Signal<BooleanArray>.getOrNull(index: Signal<Int>): Signal<Boolean?> =
    combine(this, index) { values, i -> values.getOrNull(i) }

@JvmName("toListBooleanArray")
fun Signal<BooleanArray>.toList(): Signal<List<Boolean>> = map { it.toList() }

@JvmName("toSetBooleanArray")
fun Signal<BooleanArray>.toSet(): Signal<Set<Boolean>> = map { it.toSet() }

@JvmName("contentEqualsBooleanArray")
fun Signal<BooleanArray>.contentEquals(other: Signal<BooleanArray>): Signal<Boolean> =
    combine(this, other) { a, b -> a.contentEquals(b) }

/** Publish a new array without mutating an existing snapshot. */
@JvmName("setBooleanArray")
operator fun MutableSignal<BooleanArray>.set(index: Int, value: Boolean) {
    update { values ->
        if (index !in values.indices) throw IndexOutOfBoundsException("Index $index, size ${values.size}")
        if (values[index] == value) values
        else values.copyOf().also { it[index] = value }
    }
}
