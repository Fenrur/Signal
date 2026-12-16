@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

@JvmName("lengthCharSequence")
fun Signal<CharSequence>.length(): Signal<Int> = map { it.length }

@JvmName("isEmptyCharSequence")
fun Signal<CharSequence>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyCharSequence")
fun Signal<CharSequence>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("isBlankCharSequence")
fun Signal<CharSequence>.isBlank(): Signal<Boolean> = map { it.isBlank() }

@JvmName("isNotBlankCharSequence")
fun Signal<CharSequence>.isNotBlank(): Signal<Boolean> = map { it.isNotBlank() }

@JvmName("firstOrNullCharSequence")
fun Signal<CharSequence>.firstOrNull(): Signal<Char?> = map { it.firstOrNull() }

@JvmName("lastOrNullCharSequence")
fun Signal<CharSequence>.lastOrNull(): Signal<Char?> = map { it.lastOrNull() }

@JvmName("getOrNullCharSequence")
fun Signal<CharSequence>.getOrNull(index: Int): Signal<Char?> = map { it.getOrNull(index) }

@JvmName("getOrNullCharSequence")
fun Signal<CharSequence>.getOrNull(index: Signal<Int>): Signal<Char?> =
    combine(this, index) { text, i -> text.getOrNull(i) }

@JvmName("containsCharSequence")
fun Signal<CharSequence>.contains(text: CharSequence, ignoreCase: Boolean = false): Signal<Boolean> =
    map { it.contains(text, ignoreCase) }

@JvmName("containsCharSequence")
fun Signal<CharSequence>.contains(text: Signal<CharSequence>, ignoreCase: Boolean = false): Signal<Boolean> =
    combine(this, text) { value, part -> value.contains(part, ignoreCase) }

fun Signal<CharSequence>.startsWith(prefix: CharSequence, ignoreCase: Boolean = false): Signal<Boolean> =
    map { it.startsWith(prefix, ignoreCase) }

fun Signal<CharSequence>.startsWith(prefix: Signal<CharSequence>, ignoreCase: Boolean = false): Signal<Boolean> =
    combine(this, prefix) { value, part -> value.startsWith(part, ignoreCase) }

fun Signal<CharSequence>.endsWith(suffix: CharSequence, ignoreCase: Boolean = false): Signal<Boolean> =
    map { it.endsWith(suffix, ignoreCase) }

fun Signal<CharSequence>.endsWith(suffix: Signal<CharSequence>, ignoreCase: Boolean = false): Signal<Boolean> =
    combine(this, suffix) { value, part -> value.endsWith(part, ignoreCase) }

@JvmName("indexOfCharSequence")
fun Signal<CharSequence>.indexOf(text: String, startIndex: Int = 0, ignoreCase: Boolean = false): Signal<Int> =
    map { it.indexOf(text, startIndex, ignoreCase) }

@JvmName("lastIndexOfCharSequence")
fun Signal<CharSequence>.lastIndexOf(text: String, startIndex: Int? = null, ignoreCase: Boolean = false): Signal<Int> =
    map { it.lastIndexOf(text, startIndex ?: it.lastIndex, ignoreCase) }

@JvmName("countCharSequence")
fun Signal<CharSequence>.count(predicate: (Char) -> Boolean): Signal<Int> = map { it.count(predicate) }

fun Signal<CharSequence>.matches(regex: Regex): Signal<Boolean> = map { it.matches(regex) }

fun Signal<CharSequence>.matches(regex: Signal<Regex>): Signal<Boolean> =
    combine(this, regex) { value, pattern -> value.matches(pattern) }
