@file:JvmName("OptionalSignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import java.util.Optional

/** Tests the contents of the Optional. */
fun <T : Any> Signal<Optional<T>>.isPresent(): Signal<Boolean> = map { it.isPresent }

fun <T : Any> Signal<Optional<T>>.isEmpty(): Signal<Boolean> = map { !it.isPresent }

/** Keeps the nullable signal's presence checks complementary for an empty Optional. */
fun <T : Any> Signal<Optional<T>>.isAbsent(): Signal<Boolean> = isEmpty()

fun <T : Any> Signal<Optional<T>>.getOrNull(): Signal<T?> = map { it.orElse(null) }

fun <T : Any> Signal<Optional<T>>.orElse(default: T): Signal<T> = map { it.orElse(default) }

fun <T : Any> Signal<Optional<T>>.orElse(default: Signal<T>): Signal<T> =
    combine(this, default) { optional, fallback -> optional.orElse(fallback) }

fun <T : Any, R : Any> Signal<Optional<T>>.mapOptional(transform: (T) -> R): Signal<Optional<R>> =
    map { it.map(transform) }

fun <T : Any, R : Any> Signal<Optional<T>>.flatMapOptional(
    transform: (T) -> Optional<R>
): Signal<Optional<R>> = map { it.flatMap(transform) }

fun <T : Any> Signal<Optional<T>>.filterOptional(predicate: (T) -> Boolean): Signal<Optional<T>> =
    map { it.filter(predicate) }
