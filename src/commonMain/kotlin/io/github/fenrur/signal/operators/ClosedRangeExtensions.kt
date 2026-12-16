@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

fun <T : Comparable<T>> Signal<ClosedRange<T>>.start(): Signal<T> = map { it.start }

fun <T : Comparable<T>> Signal<ClosedRange<T>>.endInclusive(): Signal<T> = map { it.endInclusive }

@JvmName("isEmptyClosedRange")
fun <T : Comparable<T>> Signal<ClosedRange<T>>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("containsClosedRange")
fun <T : Comparable<T>> Signal<ClosedRange<T>>.contains(value: T): Signal<Boolean> = map { value in it }

@JvmName("containsClosedRange")
fun <T : Comparable<T>> Signal<ClosedRange<T>>.contains(value: Signal<T>): Signal<Boolean> =
    combine(this, value) { range, x -> x in range }

/** Restrict a value to the current bounds. Empty ranges produce a signal error. */
fun <T : Comparable<T>> Signal<ClosedRange<T>>.clamp(value: Signal<T>): Signal<T> =
    combine(this, value) { range, x -> x.coerceIn(range) }
