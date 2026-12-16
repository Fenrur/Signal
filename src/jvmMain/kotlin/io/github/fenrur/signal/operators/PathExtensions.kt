@file:JvmName("PathSignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import java.nio.file.Path

fun Signal<Path>.fileName(): Signal<Path?> = map { it.fileName }

fun Signal<Path>.parent(): Signal<Path?> = map { it.parent }

fun Signal<Path>.root(): Signal<Path?> = map { it.root }

fun Signal<Path>.nameCount(): Signal<Int> = map { it.nameCount }

fun Signal<Path>.isAbsolute(): Signal<Boolean> = map { it.isAbsolute }

fun Signal<Path>.normalize(): Signal<Path> = map { it.normalize() }

fun Signal<Path>.resolve(other: String): Signal<Path> = map { it.resolve(other) }

fun Signal<Path>.resolve(other: Path): Signal<Path> = map { it.resolve(other) }

fun Signal<Path>.resolve(other: Signal<Path>): Signal<Path> =
    combine(this, other) { value, path -> value.resolve(path) }

fun Signal<Path>.relativize(other: Path): Signal<Path> = map { it.relativize(other) }

fun Signal<Path>.relativize(other: Signal<Path>): Signal<Path> =
    combine(this, other) { value, path -> value.relativize(path) }

fun Signal<Path>.startsWith(other: Path): Signal<Boolean> = map { it.startsWith(other) }

fun Signal<Path>.startsWith(other: Signal<Path>): Signal<Boolean> =
    combine(this, other) { value, path -> value.startsWith(path) }

fun Signal<Path>.endsWith(other: Path): Signal<Boolean> = map { it.endsWith(other) }

fun Signal<Path>.endsWith(other: Signal<Path>): Signal<Boolean> =
    combine(this, other) { value, path -> value.endsWith(path) }
