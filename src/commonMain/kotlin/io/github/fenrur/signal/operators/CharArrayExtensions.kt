@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("sizeCharArray")
fun Signal<CharArray>.size(): Signal<Int> = map { it.size }

@JvmName("isEmptyCharArray")
fun Signal<CharArray>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyCharArray")
fun Signal<CharArray>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("indicesCharArray")
fun Signal<CharArray>.indices(): Signal<IntRange> = map { it.indices }

@JvmName("firstOrNullCharArray")
fun Signal<CharArray>.firstOrNull(): Signal<Char?> = map { it.firstOrNull() }

@JvmName("lastOrNullCharArray")
fun Signal<CharArray>.lastOrNull(): Signal<Char?> = map { it.lastOrNull() }

@JvmName("getOrNullCharArray")
fun Signal<CharArray>.getOrNull(index: Int): Signal<Char?> = map { it.getOrNull(index) }

@JvmName("getOrNullCharArray")
fun Signal<CharArray>.getOrNull(index: Signal<Int>): Signal<Char?> =
    combine(this, index) { values, i -> values.getOrNull(i) }

@JvmName("toListCharArray")
fun Signal<CharArray>.toList(): Signal<List<Char>> = map { it.toList() }

@JvmName("toSetCharArray")
fun Signal<CharArray>.toSet(): Signal<Set<Char>> = map { it.toSet() }

@JvmName("contentEqualsCharArray")
fun Signal<CharArray>.contentEquals(other: Signal<CharArray>): Signal<Boolean> =
    combine(this, other) { a, b -> a.contentEquals(b) }

/** Publish a new array without mutating an existing snapshot. */
@JvmName("setCharArray")
operator fun MutableSignal<CharArray>.set(index: Int, value: Char) {
    update { values ->
        if (index !in values.indices) throw IndexOutOfBoundsException("Index $index, size ${values.size}")
        if (values[index] == value) values
        else values.copyOf().also { it[index] = value }
    }
}

fun Signal<CharArray>.concatToString(): Signal<String> = map { it.concatToString() }
