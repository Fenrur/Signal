@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

fun Signal<Char>.code(): Signal<Int> = map { it.code }

fun Signal<Char>.isDigit(): Signal<Boolean> = map { it.isDigit() }

fun Signal<Char>.isLetter(): Signal<Boolean> = map { it.isLetter() }

fun Signal<Char>.isLetterOrDigit(): Signal<Boolean> = map { it.isLetterOrDigit() }

fun Signal<Char>.isWhitespace(): Signal<Boolean> = map { it.isWhitespace() }

fun Signal<Char>.isUpperCase(): Signal<Boolean> = map { it.isUpperCase() }

fun Signal<Char>.isLowerCase(): Signal<Boolean> = map { it.isLowerCase() }

fun Signal<Char>.uppercaseChar(): Signal<Char> = map { it.uppercaseChar() }

fun Signal<Char>.lowercaseChar(): Signal<Char> = map { it.lowercaseChar() }

fun Signal<Char>.digitToIntOrNull(radix: Int = 10): Signal<Int?> = map { it.digitToIntOrNull(radix) }
