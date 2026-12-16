@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/**
 * Concatenates two string signals.
 */
operator fun Signal<String>.plus(other: Signal<String>): Signal<String> =
    combine(this, other) { a, b -> a + b }

/**
 * Returns true if the string is empty.
 */
@JvmName("isEmptyString")
fun Signal<String>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

/**
 * Returns true if the string is not empty.
 */
@JvmName("isNotEmptyString")
fun Signal<String>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

/**
 * Returns true if the string is blank (empty or whitespace only).
 */
fun Signal<String>.isBlank(): Signal<Boolean> = map { it.isBlank() }

/**
 * Returns true if the string is not blank.
 */
fun Signal<String>.isNotBlank(): Signal<Boolean> = map { it.isNotBlank() }

/**
 * Returns the length of the string.
 */
fun Signal<String>.length(): Signal<Int> = map { it.length }

/**
 * Trims the string.
 */
fun Signal<String>.trim(): Signal<String> = map { it.trim() }

/**
 * Converts to uppercase.
 */
fun Signal<String>.uppercase(): Signal<String> = map { it.uppercase() }

/**
 * Converts to lowercase.
 */
fun Signal<String>.lowercase(): Signal<String> = map { it.lowercase() }

/**
 * Appends to a string signal.
 */
fun MutableSignal<String>.append(suffix: String) {
    update { it + suffix }
}

/**
 * Prepends to a string signal.
 */
fun MutableSignal<String>.prepend(prefix: String) {
    update { prefix + it }
}

/**
 * Clears a string signal.
 */
fun MutableSignal<String>.clear() {
    value = ""
}

operator fun Signal<String>.plus(other: String): Signal<String> = map { it + other }

@JvmName("orEmptyString")
fun Signal<String?>.orEmpty(): Signal<String> = map { it.orEmpty() }

fun Signal<String>.ifBlank(default: String): Signal<String> = map { it.ifBlank { default } }

fun Signal<String>.trimStart(): Signal<String> = map { it.trimStart() }

fun Signal<String>.trimEnd(): Signal<String> = map { it.trimEnd() }

fun Signal<String>.removePrefix(prefix: String): Signal<String> = map { it.removePrefix(prefix) }

fun Signal<String>.removeSuffix(suffix: String): Signal<String> = map { it.removeSuffix(suffix) }

fun Signal<String>.removeSurrounding(delimiter: String): Signal<String> =
    map { it.removeSurrounding(delimiter) }

fun Signal<String>.padStart(length: Int, padChar: Char = ' '): Signal<String> =
    map { it.padStart(length, padChar) }

fun Signal<String>.padEnd(length: Int, padChar: Char = ' '): Signal<String> =
    map { it.padEnd(length, padChar) }

@JvmName("reversedString")
fun Signal<String>.reversed(): Signal<String> = map { it.reversed() }

@JvmName("takeString")
fun Signal<String>.take(n: Int): Signal<String> = map { it.take(n) }

@JvmName("takeLastString")
fun Signal<String>.takeLast(n: Int): Signal<String> = map { it.takeLast(n) }

@JvmName("dropString")
fun Signal<String>.drop(n: Int): Signal<String> = map { it.drop(n) }

@JvmName("dropLastString")
fun Signal<String>.dropLast(n: Int): Signal<String> = map { it.dropLast(n) }

/** Indices follow Kotlin substring semantics, with an exclusive end. */
fun Signal<String>.substring(startIndex: Int, endIndex: Int? = null): Signal<String> =
    map { text ->
        val end = endIndex ?: text.length
        // Some targets clamp or swap invalid bounds in their native substring implementation.
        if (startIndex < 0 || end < startIndex || end > text.length) {
            throw IndexOutOfBoundsException("Range [$startIndex, $end) for length ${text.length}")
        }
        text.substring(startIndex, end)
    }

fun Signal<String>.substringBefore(delimiter: String): Signal<String> = map { it.substringBefore(delimiter) }

fun Signal<String>.substringAfter(delimiter: String): Signal<String> = map { it.substringAfter(delimiter) }

fun Signal<String>.substringBeforeLast(delimiter: String): Signal<String> =
    map { it.substringBeforeLast(delimiter) }

fun Signal<String>.substringAfterLast(delimiter: String): Signal<String> =
    map { it.substringAfterLast(delimiter) }

fun Signal<String>.replace(oldValue: String, newValue: String, ignoreCase: Boolean = false): Signal<String> =
    map { it.replace(oldValue, newValue, ignoreCase) }

fun Signal<String>.replace(regex: Regex, replacement: String): Signal<String> =
    map { it.replace(regex, replacement) }

fun Signal<String>.split(delimiter: String, ignoreCase: Boolean = false, limit: Int = 0): Signal<List<String>> =
    map { it.split(delimiter, ignoreCase = ignoreCase, limit = limit) }

fun Signal<String>.split(regex: Regex, limit: Int = 0): Signal<List<String>> =
    map { it.split(regex, limit) }

fun Signal<String>.lines(): Signal<List<String>> = map { it.lines() }

fun Signal<String>.filterChars(predicate: (Char) -> Boolean): Signal<String> = map { it.filter(predicate) }

fun <R> Signal<String>.mapChars(transform: (Char) -> R): Signal<List<R>> = map { it.map(transform) }

fun Signal<String>.toBooleanStrictOrNull(): Signal<Boolean?> = map { it.toBooleanStrictOrNull() }

fun Signal<String>.toIntOrNull(radix: Int = 10): Signal<Int?> = map { it.toIntOrNull(radix) }

fun Signal<String>.toLongOrNull(radix: Int = 10): Signal<Long?> = map { it.toLongOrNull(radix) }

fun Signal<String>.toFloatOrNull(): Signal<Float?> = map { it.toFloatOrNull() }

fun Signal<String>.toDoubleOrNull(): Signal<Double?> = map { it.toDoubleOrNull() }

fun Signal<String>.encodeToByteArray(): Signal<ByteArray> = map { it.encodeToByteArray() }
