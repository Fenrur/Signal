@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.impl.*
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/**
 * Creates a bidirectionally-mapped [io.github.fenrur.signal.MutableSignal] with forward and reverse transforms.
 *
 * Reading applies [forward] to the source value, writing applies [reverse] before
 * setting the source. This allows creating a "lens" into a signal with a different type.
 * An update that leaves the projection equal preserves the original representation.
 * Direct assignment always runs [reverse]. A rejected write fails the observed
 * projection until its source changes or a valid write succeeds.
 *
 * Example:
 * ```kotlin
 * val stringSignal = mutableSignalOf("42")
 * val intSignal = stringSignal.bimap(
 *     forward = { it.toInt() },
 *     reverse = { it.toString() }
 * )
 * println(intSignal.value) // 42
 * intSignal.value = 100
 * println(stringSignal.value) // "100"
 * ```
 *
 * @param forward transforms source values to mapped values (read direction)
 * @param reverse transforms mapped values back to source values (write direction)
 * @return a new MutableSignal with bidirectional transformation
 */
fun <S, R> MutableSignal<S>.bimap(forward: (S) -> R, reverse: (R) -> S): MutableSignal<R> =
    BimappedSignal(this, forward, reverse)

/** Atomically replace the current value when [predicate] holds. Keep both lambdas pure. */
fun <T> MutableSignal<T>.updateIf(predicate: (T) -> Boolean, transform: (T) -> T) {
    update { if (predicate(it)) transform(it) else it }
}

/** Replace a missing value without overwriting an intervening update. */
fun <T : Any> MutableSignal<T?>.setIfNull(value: T) {
    update { it ?: value }
}
