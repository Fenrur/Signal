@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("sizeArray")
fun <T> Signal<Array<out T>>.size(): Signal<Int> = map { it.size }

@JvmName("isEmptyArray")
fun <T> Signal<Array<out T>>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyArray")
fun <T> Signal<Array<out T>>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("indicesArray")
fun <T> Signal<Array<out T>>.indices(): Signal<IntRange> = map { it.indices }

@JvmName("firstOrNullArray")
fun <T> Signal<Array<out T>>.firstOrNull(): Signal<T?> = map { it.firstOrNull() }

@JvmName("lastOrNullArray")
fun <T> Signal<Array<out T>>.lastOrNull(): Signal<T?> = map { it.lastOrNull() }

@JvmName("getOrNullArray")
fun <T> Signal<Array<out T>>.getOrNull(index: Int): Signal<T?> = map { it.getOrNull(index) }

@JvmName("getOrNullArray")
fun <T> Signal<Array<out T>>.getOrNull(index: Signal<Int>): Signal<T?> =
    combine(this, index) { values, i -> values.getOrNull(i) }

@JvmName("toListArray")
fun <T> Signal<Array<out T>>.toList(): Signal<List<T>> = map { it.toList() }

@JvmName("toSetArray")
fun <T> Signal<Array<out T>>.toSet(): Signal<Set<T>> = map { it.toSet() }

@JvmName("contentEqualsArray")
fun <T> Signal<Array<out T>>.contentEquals(other: Signal<Array<out T>>): Signal<Boolean> =
    combine(this, other) { a, b -> a.contentEquals(b) }

/** Publish a new array without mutating an existing snapshot. */
@JvmName("setArray")
operator fun <T> MutableSignal<Array<T>>.set(index: Int, value: T) {
    update { values ->
        if (index !in values.indices) throw IndexOutOfBoundsException("Index $index, size ${values.size}")
        if (values[index] == value) values
        else values.copyOf().also { it[index] = value }
    }
}

@JvmName("mapElementsArray")
fun <T, R> Signal<Array<out T>>.mapElements(transform: (T) -> R): Signal<List<R>> =
    map { it.map(transform) }

@JvmName("filterElementsArray")
fun <T> Signal<Array<out T>>.filterElements(predicate: (T) -> Boolean): Signal<List<T>> =
    map { it.filter(predicate) }
