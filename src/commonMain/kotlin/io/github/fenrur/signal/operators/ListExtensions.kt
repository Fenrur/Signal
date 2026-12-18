@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.impl.*
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/**
 * Combines a list of signals into a signal of list.
 */
fun <T> List<Signal<T>>.combineAll(): Signal<List<T>> =
    CombinedListSignal(this)

/**
 * Returns the size of the list.
 */
fun <T> Signal<List<T>>.size(): Signal<Int> = map { it.size }

/**
 * Returns true if the list is empty.
 */
@JvmName("isEmptyList")
fun <T> Signal<List<T>>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

/**
 * Returns true if the list is not empty.
 */
@JvmName("isNotEmptyList")
fun <T> Signal<List<T>>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

/**
 * Returns the first element or null.
 */
fun <T> Signal<List<T>>.firstOrNull(): Signal<T?> = map { it.firstOrNull() }

/**
 * Returns the last element or null.
 */
fun <T> Signal<List<T>>.lastOrNull(): Signal<T?> = map { it.lastOrNull() }

/**
 * Returns element at index or null.
 */
fun <T> Signal<List<T>>.getOrNull(index: Int): Signal<T?> = map { it.getOrNull(index) }

/**
 * Returns element at index from a signal.
 */
fun <T> Signal<List<T>>.getOrNull(index: Signal<Int>): Signal<T?> =
    combine(this, index) { list, i -> list.getOrNull(i) }

/**
 * Returns true if list contains the element.
 */
fun <T> Signal<List<T>>.contains(element: T): Signal<Boolean> = map { element in it }

/**
 * Returns true if list contains the element from another signal.
 */
fun <T> Signal<List<T>>.contains(element: Signal<T>): Signal<Boolean> =
    combine(this, element) { list, e -> e in list }

/**
 * Filters the list.
 */
fun <T> Signal<List<T>>.filterList(predicate: (T) -> Boolean): Signal<List<T>> =
    map { it.filter(predicate) }

/**
 * Maps the list elements.
 */
fun <T, R> Signal<List<T>>.mapList(transform: (T) -> R): Signal<List<R>> =
    map { it.map(transform) }

/**
 * FlatMaps the list elements.
 */
fun <T, R> Signal<List<T>>.flatMapList(transform: (T) -> Iterable<R>): Signal<List<R>> =
    map { it.flatMap(transform) }

/**
 * Sorts the list.
 */
fun <T : Comparable<T>> Signal<List<T>>.sorted(): Signal<List<T>> = map { it.sorted() }

/**
 * Sorts the list descending.
 */
fun <T : Comparable<T>> Signal<List<T>>.sortedDescending(): Signal<List<T>> =
    map { it.sortedDescending() }

/**
 * Sorts by a selector.
 */
fun <T, R : Comparable<R>> Signal<List<T>>.sortedBy(selector: (T) -> R): Signal<List<T>> =
    map { it.sortedBy(selector) }

/**
 * Reverses the list.
 */
fun <T> Signal<List<T>>.reversed(): Signal<List<T>> = map { it.reversed() }

/**
 * Takes first n elements.
 */
fun <T> Signal<List<T>>.take(n: Int): Signal<List<T>> = map { it.take(n) }

/**
 * Drops first n elements.
 */
fun <T> Signal<List<T>>.drop(n: Int): Signal<List<T>> = map { it.drop(n) }

/**
 * Returns distinct elements.
 */
fun <T> Signal<List<T>>.distinct(): Signal<List<T>> = map { it.distinct() }

/**
 * Joins elements to string.
 */
fun <T> Signal<List<T>>.joinToString(
    separator: String = ", ",
    prefix: String = "",
    postfix: String = ""
): Signal<String> = map { it.joinToString(separator, prefix, postfix) }

/**
 * Adds element to a list signal.
 */
@JvmName("addToList")
fun <T> MutableSignal<List<T>>.add(element: T) {
    update { it + element }
}

/**
 * Adds all elements to a list signal.
 */
fun <T> MutableSignal<List<T>>.addAll(elements: Collection<T>) {
    update { it + elements }
}

/**
 * Removes element from a list signal.
 */
@JvmName("removeFromList")
fun <T> MutableSignal<List<T>>.remove(element: T) {
    update { it - element }
}

/**
 * Removes the element at [index]. An invalid index throws [IndexOutOfBoundsException].
 */
fun <T> MutableSignal<List<T>>.removeAt(index: Int) {
    update { list ->
        list.checkIndex(index)
        list.toMutableList().apply { removeAt(index) }
    }
}

/**
 * Clears a list signal.
 */
fun <T> MutableSignal<List<T>>.clearList() {
    value = emptyList()
}

// Strict access follows List.get. Use getOrNull for indexes that may be absent.

@JvmName("lastIndexList")
fun <T> Signal<List<T>>.lastIndex(): Signal<Int> = map { it.lastIndex }

// A raw out-of-bounds array access can trap the Wasm runtime before a signal
// can turn the exception into Result.failure. Validate against this snapshot.
private fun List<*>.checkIndex(index: Int, allowEnd: Boolean = false) {
    if (index < 0 || index > size || (!allowEnd && index == size)) {
        throw IndexOutOfBoundsException("Index $index, size $size")
    }
}

private fun <T> List<T>.checkedGet(index: Int): T {
    checkIndex(index)
    return this[index]
}

private fun <T> List<T>.checkedSubList(from: Int, to: Int): List<T> {
    checkIndex(from, allowEnd = true)
    checkIndex(to, allowEnd = true)
    require(from <= to) { "Start index exceeds end index" }
    return subList(from, to).toList()
}

private fun <T> List<T>.checkedSlice(indices: IntRange): List<T> {
    if (indices.isEmpty()) return emptyList()
    checkIndex(indices.first)
    checkIndex(indices.last)
    return slice(indices)
}

@JvmName("getList")
operator fun <T> Signal<List<T>>.get(index: Int): Signal<T> = map { it.checkedGet(index) }

@JvmName("getListSignal")
operator fun <T> Signal<List<T>>.get(index: Signal<Int>): Signal<T> =
    combine(this, index) { items, operand -> items.checkedGet(operand) }

@JvmName("getOrElseList")
fun <T> Signal<List<T>>.getOrElse(index: Int, defaultValue: (Int) -> T): Signal<T> =
    map { it.getOrElse(index, defaultValue) }

@JvmName("getOrElseListSignal")
fun <T> Signal<List<T>>.getOrElse(index: Signal<Int>, defaultValue: (Int) -> T): Signal<T> =
    combine(this, index) { list, i -> list.getOrElse(i, defaultValue) }

/** Assumes the list is sorted in ascending order. */
@JvmName("binarySearchList")
fun <T : Comparable<T>> Signal<List<T>>.binarySearch(element: T): Signal<Int> =
    map { it.binarySearch(element) }

/** Assumes the list is sorted in ascending order. */
@JvmName("binarySearchListSignal")
fun <T : Comparable<T>> Signal<List<T>>.binarySearch(element: Signal<T>): Signal<Int> =
    combine(this, element) { items, operand -> items.binarySearch(operand) }

// Subsequences and order.

@JvmName("takeListSignal")
fun <T> Signal<List<T>>.take(n: Signal<Int>): Signal<List<T>> =
    combine(this, n) { list, count -> list.take(count) }

@JvmName("dropListSignal")
fun <T> Signal<List<T>>.drop(n: Signal<Int>): Signal<List<T>> =
    combine(this, n) { list, count -> list.drop(count) }

@JvmName("takeLastList")
fun <T> Signal<List<T>>.takeLast(n: Int): Signal<List<T>> = map { it.takeLast(n) }

@JvmName("takeLastListSignal")
fun <T> Signal<List<T>>.takeLast(n: Signal<Int>): Signal<List<T>> =
    combine(this, n) { items, operand -> items.takeLast(operand) }

@JvmName("dropLastList")
fun <T> Signal<List<T>>.dropLast(n: Int): Signal<List<T>> = map { it.dropLast(n) }

@JvmName("dropLastListSignal")
fun <T> Signal<List<T>>.dropLast(n: Signal<Int>): Signal<List<T>> =
    combine(this, n) { items, operand -> items.dropLast(operand) }

@JvmName("takeLastWhileList")
fun <T> Signal<List<T>>.takeLastWhile(predicate: (T) -> Boolean): Signal<List<T>> =
    map { it.takeLastWhile(predicate) }

@JvmName("dropLastWhileList")
fun <T> Signal<List<T>>.dropLastWhile(predicate: (T) -> Boolean): Signal<List<T>> =
    map { it.dropLastWhile(predicate) }

@JvmName("sliceList")
fun <T> Signal<List<T>>.slice(indices: IntRange): Signal<List<T>> = map { it.checkedSlice(indices) }

@JvmName("sliceListSignal")
fun <T> Signal<List<T>>.slice(indices: Signal<IntRange>): Signal<List<T>> =
    combine(this, indices) { items, operand -> items.checkedSlice(operand) }

@JvmName("subListOfList")
fun <T> Signal<List<T>>.subList(fromIndex: Int, toIndex: Int): Signal<List<T>> =
    map { it.checkedSubList(fromIndex, toIndex) }

@JvmName("subListOfListSignals")
fun <T> Signal<List<T>>.subList(fromIndex: Signal<Int>, toIndex: Signal<Int>): Signal<List<T>> =
    combine(this, fromIndex, toIndex) { list, from, to -> list.checkedSubList(from, to) }

@JvmName("sortedByDescendingList")
fun <T, R : Comparable<R>> Signal<List<T>>.sortedByDescending(selector: (T) -> R?): Signal<List<T>> =
    map { it.sortedByDescending(selector) }

@JvmName("sortedWithList")
fun <T> Signal<List<T>>.sortedWith(comparator: Comparator<in T>): Signal<List<T>> =
    map { it.sortedWith(comparator) }

@JvmName("plusList")
operator fun <T> Signal<List<T>>.plus(other: Collection<T>): Signal<List<T>> = map { it.plus(other) }

@JvmName("plusListSignal")
operator fun <T> Signal<List<T>>.plus(other: Signal<Collection<T>>): Signal<List<T>> =
    combine(this, other) { items, operand -> items.plus(operand) }

@JvmName("minusList")
operator fun <T> Signal<List<T>>.minus(other: Collection<T>): Signal<List<T>> = map { it.minus(other) }

@JvmName("minusListSignal")
operator fun <T> Signal<List<T>>.minus(other: Signal<Collection<T>>): Signal<List<T>> =
    combine(this, other) { items, operand -> items.minus(operand) }

// Atomic replacements. Indexed edits never modify a previously emitted list.

@JvmName("setList")
operator fun <T> MutableSignal<List<T>>.set(index: Int, value: T) {
    update { list ->
        list.checkIndex(index)
        list.toMutableList().apply { set(index, value) }
    }
}

@JvmName("updateAtList")
fun <T> MutableSignal<List<T>>.updateAt(index: Int, transform: (T) -> T) {
    update { list ->
        val value = transform(list.checkedGet(index))
        list.toMutableList().apply { set(index, value) }
    }
}

@JvmName("addListAt")
fun <T> MutableSignal<List<T>>.add(index: Int, element: T) {
    update { list ->
        list.checkIndex(index, allowEnd = true)
        list.toMutableList().apply { add(index, element) }
    }
}

@JvmName("addAllListAt")
fun <T> MutableSignal<List<T>>.addAll(index: Int, elements: Collection<T>) {
    update { list ->
        list.checkIndex(index, allowEnd = true)
        list.toMutableList().apply { addAll(index, elements) }
    }
}

@JvmName("removeAllList")
fun <T> MutableSignal<List<T>>.removeAll(elements: Collection<T>) {
    update { it - elements.toSet() }
}

@JvmName("removeAllListWhere")
fun <T> MutableSignal<List<T>>.removeAll(predicate: (T) -> Boolean) {
    update { it.filterNot(predicate) }
}

@JvmName("retainAllList")
fun <T> MutableSignal<List<T>>.retainAll(elements: Collection<T>) {
    update { values -> values.filter { it in elements } }
}

@JvmName("retainAllListWhere")
fun <T> MutableSignal<List<T>>.retainAll(predicate: (T) -> Boolean) {
    update { it.filter(predicate) }
}

@JvmName("replaceAllList")
fun <T> MutableSignal<List<T>>.replaceAll(transform: (T) -> T) {
    update { it.map(transform) }
}

@JvmName("swapList")
fun <T> MutableSignal<List<T>>.swap(first: Int, second: Int) {
    update { list ->
        list.checkIndex(first)
        list.checkIndex(second)
        list.toMutableList().apply {
            set(first, list[second])
            set(second, list[first])
        }
    }
}

@JvmName("reverseList")
fun <T> MutableSignal<List<T>>.reverse() {
    update { it.reversed() }
}

@JvmName("sortList")
fun <T : Comparable<T>> MutableSignal<List<T>>.sort() {
    update { it.sorted() }
}

@JvmName("sortDescendingList")
fun <T : Comparable<T>> MutableSignal<List<T>>.sortDescending() {
    update { it.sortedDescending() }
}

@JvmName("sortByList")
fun <T, R : Comparable<R>> MutableSignal<List<T>>.sortBy(selector: (T) -> R?) {
    update { it.sortedBy(selector) }
}

@JvmName("sortByDescendingList")
fun <T, R : Comparable<R>> MutableSignal<List<T>>.sortByDescending(selector: (T) -> R?) {
    update { it.sortedByDescending(selector) }
}

@JvmName("sortWithList")
fun <T> MutableSignal<List<T>>.sortWith(comparator: Comparator<in T>) {
    update { it.sortedWith(comparator) }
}

@JvmName("orEmptyList")
fun <T> Signal<List<T>?>.orEmpty(): Signal<List<T>> = map { it ?: emptyList() }

@JvmName("clearListValue")
fun <T> MutableSignal<List<T>>.clear() = clearList()
