@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/**
 * Adds element to a set signal.
 */
@JvmName("addToSet")
fun <T> MutableSignal<Set<T>>.add(element: T) {
    update { it + element }
}

/**
 * Removes element from a set signal.
 */
@JvmName("removeFromSet")
fun <T> MutableSignal<Set<T>>.remove(element: T) {
    update { it - element }
}

/**
 * Clears a set signal.
 */
fun <T> MutableSignal<Set<T>>.clearSet() {
    value = emptySet()
}

// Algebra on sets. Membership checks are shared with Collection.

@JvmName("unionSet")
infix fun <T> Signal<Set<T>>.union(other: Set<T>): Signal<Set<T>> = map { it.union(other) }

@JvmName("unionSetSignal")
infix fun <T> Signal<Set<T>>.union(other: Signal<Set<T>>): Signal<Set<T>> =
    combine(this, other) { items, operand -> items.union(operand) }

@JvmName("intersectSet")
infix fun <T> Signal<Set<T>>.intersect(other: Set<T>): Signal<Set<T>> = map { it.intersect(other) }

@JvmName("intersectSetSignal")
infix fun <T> Signal<Set<T>>.intersect(other: Signal<Set<T>>): Signal<Set<T>> =
    combine(this, other) { items, operand -> items.intersect(operand) }

@JvmName("subtractSet")
infix fun <T> Signal<Set<T>>.subtract(other: Set<T>): Signal<Set<T>> = map { it.subtract(other) }

@JvmName("subtractSetSignal")
infix fun <T> Signal<Set<T>>.subtract(other: Signal<Set<T>>): Signal<Set<T>> =
    combine(this, other) { items, operand -> items.subtract(operand) }

@JvmName("plusSet")
operator fun <T> Signal<Set<T>>.plus(other: Set<T>): Signal<Set<T>> = map { it.plus(other) }

@JvmName("plusSetSignal")
operator fun <T> Signal<Set<T>>.plus(other: Signal<Set<T>>): Signal<Set<T>> =
    combine(this, other) { items, operand -> items.plus(operand) }

@JvmName("minusSet")
operator fun <T> Signal<Set<T>>.minus(other: Set<T>): Signal<Set<T>> = map { it.minus(other) }

@JvmName("minusSetSignal")
operator fun <T> Signal<Set<T>>.minus(other: Signal<Set<T>>): Signal<Set<T>> =
    combine(this, other) { items, operand -> items.minus(operand) }

@JvmName("isSubsetOfSet")
fun <T> Signal<Set<T>>.isSubsetOf(other: Set<T>): Signal<Boolean> =
    map { left -> other.containsAll(left) }

@JvmName("isSubsetOfSetSignal")
fun <T> Signal<Set<T>>.isSubsetOf(other: Signal<Set<T>>): Signal<Boolean> =
    combine(this, other) { left, right -> right.containsAll(left) }

@JvmName("isDisjointSet")
fun <T> Signal<Set<T>>.isDisjoint(other: Set<T>): Signal<Boolean> =
    map { left -> left.none { it in other } }

@JvmName("isDisjointSetSignal")
fun <T> Signal<Set<T>>.isDisjoint(other: Signal<Set<T>>): Signal<Boolean> =
    combine(this, other) { left, right -> left.none { it in right } }

@JvmName("symmetricDifferenceSet")
fun <T> Signal<Set<T>>.symmetricDifference(other: Set<T>): Signal<Set<T>> =
    map { left -> (left - other) + (other - left) }

@JvmName("symmetricDifferenceSetSignal")
fun <T> Signal<Set<T>>.symmetricDifference(other: Signal<Set<T>>): Signal<Set<T>> =
    combine(this, other) { left, right -> (left - right) + (right - left) }

@JvmName("filterSetSet")
fun <T> Signal<Set<T>>.filterSet(predicate: (T) -> Boolean): Signal<Set<T>> =
    map { it.filterTo(linkedSetOf(), predicate) }

@JvmName("mapSetSet")
fun <T, R> Signal<Set<T>>.mapSet(transform: (T) -> R): Signal<Set<R>> =
    map { it.mapTo(linkedSetOf(), transform) }

// Updates with set semantics.

@JvmName("addAllSet")
fun <T> MutableSignal<Set<T>>.addAll(elements: Collection<T>) {
    update { it + elements }
}

@JvmName("removeAllSet")
fun <T> MutableSignal<Set<T>>.removeAll(elements: Collection<T>) {
    update { it - elements.toSet() }
}

@JvmName("removeAllSetWhere")
fun <T> MutableSignal<Set<T>>.removeAll(predicate: (T) -> Boolean) {
    update { it.filterNotTo(linkedSetOf(), predicate) }
}

@JvmName("retainAllSet")
fun <T> MutableSignal<Set<T>>.retainAll(elements: Collection<T>) {
    update { it.intersect(elements) }
}

@JvmName("retainAllSetWhere")
fun <T> MutableSignal<Set<T>>.retainAll(predicate: (T) -> Boolean) {
    update { it.filterTo(linkedSetOf(), predicate) }
}

@JvmName("toggleSet")
fun <T> MutableSignal<Set<T>>.toggle(element: T) {
    update { if (element in it) it - element else it + element }
}

@JvmName("orEmptySet")
fun <T> Signal<Set<T>?>.orEmpty(): Signal<Set<T>> = map { it ?: emptySet() }

@JvmName("clearSetValue")
fun <T> MutableSignal<Set<T>>.clear() = clearSet()
