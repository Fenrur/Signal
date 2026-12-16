@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// List and Set signals inherit these queries through Signal covariance.

@JvmName("sizeCollection")
fun <T> Signal<Collection<T>>.size(): Signal<Int> = map { it.size }

@JvmName("indicesCollection")
fun <T> Signal<Collection<T>>.indices(): Signal<IntRange> = map { it.indices }

@JvmName("isEmptyCollection")
fun <T> Signal<Collection<T>>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyCollection")
fun <T> Signal<Collection<T>>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("containsCollection")
fun <T> Signal<Collection<T>>.contains(element: T): Signal<Boolean> = map { it.contains(element) }

@JvmName("containsCollectionSignal")
fun <T> Signal<Collection<T>>.contains(element: Signal<T>): Signal<Boolean> =
    combine(this, element) { items, operand -> items.contains(operand) }

@JvmName("containsAllCollection")
fun <T> Signal<Collection<T>>.containsAll(elements: Collection<T>): Signal<Boolean> =
    map { it.containsAll(elements) }

@JvmName("containsAllCollectionSignal")
fun <T> Signal<Collection<T>>.containsAll(elements: Signal<Collection<T>>): Signal<Boolean> =
    combine(this, elements) { items, operand -> items.containsAll(operand) }

// Updates create a new collection and leave earlier snapshots untouched.

@JvmName("addCollection")
fun <T> MutableSignal<Collection<T>>.add(element: T) {
    update { it + element }
}

@JvmName("addAllCollection")
fun <T> MutableSignal<Collection<T>>.addAll(elements: Collection<T>) {
    update { it + elements }
}

/** Removes the first matching occurrence. */
@JvmName("removeCollection")
fun <T> MutableSignal<Collection<T>>.remove(element: T) {
    update { it - element }
}

@JvmName("removeAllCollection")
fun <T> MutableSignal<Collection<T>>.removeAll(elements: Collection<T>) {
    update { it - elements.toSet() }
}

@JvmName("retainAllCollection")
fun <T> MutableSignal<Collection<T>>.retainAll(elements: Collection<T>) {
    update { values -> values.filter { it in elements } }
}

@JvmName("removeAllCollectionWhere")
fun <T> MutableSignal<Collection<T>>.removeAll(predicate: (T) -> Boolean) {
    update { it.filterNot(predicate) }
}

fun <T> MutableSignal<Collection<T>>.clearCollection() {
    value = emptyList()
}

@JvmName("orEmptyCollection")
fun <T> Signal<Collection<T>?>.orEmpty(): Signal<Collection<T>> = map { it ?: emptyList() }

@JvmName("clearCollectionValue")
fun <T> MutableSignal<Collection<T>>.clear() = clearCollection()
