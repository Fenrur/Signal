@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("firstTriple")
fun <A, B, C> Signal<Triple<A, B, C>>.first(): Signal<A> = map { it.first }

@JvmName("component1Triple")
operator fun <A, B, C> Signal<Triple<A, B, C>>.component1(): Signal<A> = first()

@JvmName("mapFirstTriple")
fun <A, B, C, R> Signal<Triple<A, B, C>>.mapFirst(transform: (A) -> R): Signal<Triple<R, B, C>> =
    map { Triple(transform(it.first), it.second, it.third) }

@JvmName("secondTriple")
fun <A, B, C> Signal<Triple<A, B, C>>.second(): Signal<B> = map { it.second }

@JvmName("component2Triple")
operator fun <A, B, C> Signal<Triple<A, B, C>>.component2(): Signal<B> = second()

@JvmName("mapSecondTriple")
fun <A, B, C, R> Signal<Triple<A, B, C>>.mapSecond(transform: (B) -> R): Signal<Triple<A, R, C>> =
    map { Triple(it.first, transform(it.second), it.third) }

@JvmName("thirdTriple")
fun <A, B, C> Signal<Triple<A, B, C>>.third(): Signal<C> = map { it.third }

@JvmName("component3Triple")
operator fun <A, B, C> Signal<Triple<A, B, C>>.component3(): Signal<C> = third()

@JvmName("mapThirdTriple")
fun <A, B, C, R> Signal<Triple<A, B, C>>.mapThird(transform: (C) -> R): Signal<Triple<A, B, R>> =
    map { Triple(it.first, it.second, transform(it.third)) }

@JvmName("toListTriple")
fun <T> Signal<Triple<T, T, T>>.toList(): Signal<List<T>> = map { it.toList() }
