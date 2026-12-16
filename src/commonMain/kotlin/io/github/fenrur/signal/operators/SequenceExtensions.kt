@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/** Use repeatable sequences. Terminal operations consume the current sequence on evaluation. */
@JvmName("toListSequence")
fun <T> Signal<Sequence<T>>.toList(): Signal<List<T>> = map { it.toList() }

@JvmName("toSetSequence")
fun <T> Signal<Sequence<T>>.toSet(): Signal<Set<T>> = map { it.toSet() }

@JvmName("firstOrNullSequence")
fun <T> Signal<Sequence<T>>.firstOrNull(): Signal<T?> = map { it.firstOrNull() }

@JvmName("lastOrNullSequence")
fun <T> Signal<Sequence<T>>.lastOrNull(): Signal<T?> = map { it.lastOrNull() }

@JvmName("countSequence")
fun <T> Signal<Sequence<T>>.count(): Signal<Int> = map { it.count() }

@JvmName("anySequence")
fun <T> Signal<Sequence<T>>.any(predicate: (T) -> Boolean): Signal<Boolean> = map { it.any(predicate) }

@JvmName("allSequence")
fun <T> Signal<Sequence<T>>.all(predicate: (T) -> Boolean): Signal<Boolean> = map { it.all(predicate) }

@JvmName("noneSequence")
fun <T> Signal<Sequence<T>>.none(predicate: (T) -> Boolean): Signal<Boolean> = map { it.none(predicate) }

@JvmName("mapElementsSequence")
fun <T, R> Signal<Sequence<T>>.mapElements(transform: (T) -> R): Signal<Sequence<R>> =
    map { it.map(transform) }

@JvmName("filterElementsSequence")
fun <T> Signal<Sequence<T>>.filterElements(predicate: (T) -> Boolean): Signal<Sequence<T>> =
    map { it.filter(predicate) }

@JvmName("takeSequence")
fun <T> Signal<Sequence<T>>.take(n: Int): Signal<Sequence<T>> = map { it.take(n) }

@JvmName("dropSequence")
fun <T> Signal<Sequence<T>>.drop(n: Int): Signal<Sequence<T>> = map { it.drop(n) }

@JvmName("distinctSequence")
fun <T> Signal<Sequence<T>>.distinct(): Signal<Sequence<T>> = map { it.distinct() }

@JvmName("foldSequence")
fun <T, R> Signal<Sequence<T>>.fold(initial: R, operation: (R, T) -> R): Signal<R> =
    map { it.fold(initial, operation) }

@JvmName("orEmptySequence")
fun <T> Signal<Sequence<T>?>.orEmpty(): Signal<Sequence<T>> = map { it ?: emptySequence() }
