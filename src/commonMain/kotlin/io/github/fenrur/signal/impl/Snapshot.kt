package io.github.fenrur.signal.impl

/** The result and the exact revision that produced it travel together. */
internal class Snapshot<out T>(val version: Long, val result: Result<T>)
