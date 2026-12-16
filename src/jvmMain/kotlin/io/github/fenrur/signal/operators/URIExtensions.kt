@file:JvmName("URISignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import java.net.URI

fun Signal<URI>.scheme(): Signal<String?> = map { it.scheme }

fun Signal<URI>.host(): Signal<String?> = map { it.host }

fun Signal<URI>.port(): Signal<Int> = map { it.port }

fun Signal<URI>.path(): Signal<String?> = map { it.path }

fun Signal<URI>.rawPath(): Signal<String?> = map { it.rawPath }

fun Signal<URI>.query(): Signal<String?> = map { it.query }

fun Signal<URI>.fragment(): Signal<String?> = map { it.fragment }

fun Signal<URI>.isAbsolute(): Signal<Boolean> = map { it.isAbsolute }

fun Signal<URI>.normalize(): Signal<URI> = map { it.normalize() }

fun Signal<URI>.toASCIIString(): Signal<String> = map { it.toASCIIString() }

fun Signal<URI>.resolve(other: String): Signal<URI> = map { it.resolve(other) }

fun Signal<URI>.resolve(other: URI): Signal<URI> = map { it.resolve(other) }

fun Signal<URI>.resolve(other: Signal<URI>): Signal<URI> =
    combine(this, other) { value, uri -> value.resolve(uri) }

fun Signal<URI>.relativize(other: URI): Signal<URI> = map { it.relativize(other) }

fun Signal<URI>.relativize(other: Signal<URI>): Signal<URI> =
    combine(this, other) { value, uri -> value.relativize(uri) }
