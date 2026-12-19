@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.signalOf
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/**
 * Filters out null values.
 *
 * @return signal of non-null values
 * @throws IllegalStateException if the initial value is null
 */
fun <T : Any> Signal<T?>.filterNotNull(): Signal<T> = mapNotNull { it }

/**
 * Provides a default value for nullable signals.
 */
fun <T : Any> Signal<T?>.orDefault(default: T): Signal<T> = map { it ?: default }

/**
 * Reads and observes the fallback only while the main value is null.
 */
fun <T : Any> Signal<T?>.orDefault(default: Signal<T>): Signal<T> =
    flatMap { value -> if (value == null) default else signalOf(value) }

/**
 * Uses value from fallback signal if this signal's value is null.
 */
fun <T : Any> Signal<T?>.orElse(fallback: Signal<T>): Signal<T> = orDefault(fallback)

/**
 * Converts a nullable signal to an optional-style signal.
 * Returns true if value is present (non-null).
 */
fun <T : Any> Signal<T?>.isPresent(): Signal<Boolean> = map { it != null }

/**
 * Returns true if value is null.
 */
fun <T : Any> Signal<T?>.isAbsent(): Signal<Boolean> = map { it == null }

/** Apply [transform] to present values. Missing values propagate as null. */
fun <T : Any, R> Signal<T?>.mapPresent(transform: (T) -> R): Signal<R?> =
    map { it?.let(transform) }

/** Supply a value on demand whenever the source becomes null. */
fun <T : Any> Signal<T?>.orElseGet(default: () -> T): Signal<T> = map { it ?: default() }
