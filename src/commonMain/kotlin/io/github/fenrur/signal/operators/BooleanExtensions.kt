@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.signalOf
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/**
 * Negates a boolean signal.
 */
operator fun Signal<Boolean>.not(): Signal<Boolean> = map { !it }

/**
 * Logical AND of two boolean signals.
 */
infix fun Signal<Boolean>.and(other: Signal<Boolean>): Signal<Boolean> =
    combine(this, other) { a, b -> a && b }

/**
 * Logical OR of two boolean signals.
 */
infix fun Signal<Boolean>.or(other: Signal<Boolean>): Signal<Boolean> =
    combine(this, other) { a, b -> a || b }

/**
 * Logical XOR of two boolean signals.
 */
infix fun Signal<Boolean>.xor(other: Signal<Boolean>): Signal<Boolean> =
    combine(this, other) { a, b -> a xor b }

/**
 * Returns true if all signals are true.
 */
fun allOf(vararg signals: Signal<Boolean>): Signal<Boolean> =
    combineAll(*signals).map { it.all { v -> v } }

/**
 * Returns true if any signal is true.
 */
fun anyOf(vararg signals: Signal<Boolean>): Signal<Boolean> =
    combineAll(*signals).map { it.any { v -> v } }

/**
 * Returns true if no signal is true.
 */
fun noneOf(vararg signals: Signal<Boolean>): Signal<Boolean> =
    combineAll(*signals).map { it.none { v -> v } }

/**
 * Toggles a boolean signal.
 */
fun MutableSignal<Boolean>.toggle() {
    update { !it }
}

infix fun Signal<Boolean>.and(other: Boolean): Signal<Boolean> = map { it && other }

infix fun Signal<Boolean>.or(other: Boolean): Signal<Boolean> = map { it || other }

infix fun Signal<Boolean>.xor(other: Boolean): Signal<Boolean> = map { it xor other }

fun <T> Signal<Boolean>.ifElse(whenTrue: T, whenFalse: T): Signal<T> =
    map { if (it) whenTrue else whenFalse }

/** Subscribe only to the selected branch and switch when the condition changes. */
fun <T> Signal<Boolean>.ifElse(whenTrue: Signal<T>, whenFalse: Signal<T>): Signal<T> =
    flatMap { if (it) whenTrue else whenFalse }

/** Observe the true branch only while selected. */
fun <T> Signal<Boolean>.ifElse(whenTrue: Signal<T>, whenFalse: T): Signal<T> =
    ifElse(whenTrue, signalOf(whenFalse))

/** Observe the false branch only while selected. */
fun <T> Signal<Boolean>.ifElse(whenTrue: T, whenFalse: Signal<T>): Signal<T> =
    ifElse(signalOf(whenTrue), whenFalse)

@JvmName("orFalseBoolean")
fun Signal<Boolean?>.orFalse(): Signal<Boolean> = map { it ?: false }
