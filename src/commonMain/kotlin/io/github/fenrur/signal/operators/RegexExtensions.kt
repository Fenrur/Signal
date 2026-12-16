@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

fun Signal<Regex>.pattern(): Signal<String> = map { it.pattern }

fun Signal<Regex>.containsMatchIn(input: CharSequence): Signal<Boolean> = map { it.containsMatchIn(input) }

fun Signal<Regex>.containsMatchIn(input: Signal<CharSequence>): Signal<Boolean> =
    combine(this, input) { regex, text -> regex.containsMatchIn(text) }

/** Return the matched text, avoiding retention of a platform-specific match object. */
fun Signal<Regex>.findText(input: CharSequence): Signal<String?> = map { it.find(input)?.value }

fun Signal<Regex>.findAllText(input: CharSequence): Signal<List<String>> =
    map { regex -> regex.findAll(input).map { it.value }.toList() }
