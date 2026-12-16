@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("firstPair")
fun <A, B> Signal<Pair<A, B>>.first(): Signal<A> = map { it.first }

@JvmName("component1Pair")
operator fun <A, B> Signal<Pair<A, B>>.component1(): Signal<A> = first()

@JvmName("mapFirstPair")
fun <A, B, R> Signal<Pair<A, B>>.mapFirst(transform: (A) -> R): Signal<Pair<R, B>> =
    map { Pair(transform(it.first), it.second) }

@JvmName("secondPair")
fun <A, B> Signal<Pair<A, B>>.second(): Signal<B> = map { it.second }

@JvmName("component2Pair")
operator fun <A, B> Signal<Pair<A, B>>.component2(): Signal<B> = second()

@JvmName("mapSecondPair")
fun <A, B, R> Signal<Pair<A, B>>.mapSecond(transform: (B) -> R): Signal<Pair<A, R>> =
    map { Pair(it.first, transform(it.second)) }

fun <A, B> Signal<Pair<A, B>>.swap(): Signal<Pair<B, A>> = map { it.second to it.first }

@JvmName("toListPair")
fun <T> Signal<Pair<T, T>>.toList(): Signal<List<T>> = map { it.toList() }
