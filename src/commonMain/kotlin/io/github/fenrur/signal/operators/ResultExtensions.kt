@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

fun <T> Signal<Result<T>>.isSuccess(): Signal<Boolean> = map { it.isSuccess }

fun <T> Signal<Result<T>>.isFailure(): Signal<Boolean> = map { it.isFailure }

fun <T> Signal<Result<T>>.getOrNull(): Signal<T?> = map { it.getOrNull() }

fun <T> Signal<Result<T>>.exceptionOrNull(): Signal<Throwable?> = map { it.exceptionOrNull() }

/** Turn a failed value into a signal error. A later successful result recovers. */
fun <T> Signal<Result<T>>.getOrThrow(): Signal<T> = map { it.getOrThrow() }

@JvmName("getOrDefaultResult")
fun <T> Signal<Result<T>>.getOrDefault(default: T): Signal<T> = map { it.getOrDefault(default) }

@JvmName("getOrElseResult")
fun <T> Signal<Result<T>>.getOrElse(onFailure: (Throwable) -> T): Signal<T> =
    map { it.getOrElse(onFailure) }

@JvmName("foldResult")
fun <T, R> Signal<Result<T>>.fold(onSuccess: (T) -> R, onFailure: (Throwable) -> R): Signal<R> =
    map { it.fold(onSuccess, onFailure) }

fun <T, R> Signal<Result<T>>.mapSuccess(transform: (T) -> R): Signal<Result<R>> =
    map { it.map(transform) }

fun <T> Signal<Result<T>>.recover(transform: (Throwable) -> T): Signal<Result<T>> =
    map { it.recover(transform) }
