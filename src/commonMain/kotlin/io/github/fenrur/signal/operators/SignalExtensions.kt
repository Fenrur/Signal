@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.impl.*
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/**
 * Transforms this signal's values using the given function.
 *
 * @param transform the transformation function
 * @return a new signal with transformed values
 */
fun <S, R> Signal<S>.map(transform: (S) -> R): Signal<R> =
    MappedSignal(this, transform)

/**
 * Maps values and filters out nulls.
 *
 * Note: Signals always have a value, so if the transform returns null,
 * the last non-null transformed value is retained.
 * Uses lazy subscription to prevent memory leaks.
 *
 * @param transform transformation that may return null
 * @return signal of non-null transformed values
 * @throws IllegalStateException if the initial transformation returns null
 */
fun <S, R : Any> Signal<S>.mapNotNull(transform: (S) -> R?): Signal<R> =
    MapNotNullSignal(this, transform)

/**
 * Accumulates observed changes, starting with `accumulator(initial, value)`.
 *
 * This signal is lazy. Without subscribers or downstream observers, only the
 * most recent change since the preceding read contributes to the next result.
 * For example, starting at 1 and writing 2 then 3 without reading, a sum
 * seeded with 0 returns 4. With an active subscription it returns 6.
 *
 * @param initial the initial accumulator value
 * @param accumulator function combining accumulator with each new value
 * @return signal of accumulated values
 */
fun <T, R> Signal<T>.scan(initial: R, accumulator: (acc: R, value: T) -> R): Signal<R> =
    ScanSignal(this, initial, accumulator)

/**
 * Uses the current value as the initial result, then accumulates observed
 * changes with the same lazy semantics as [scan].
 *
 * @param accumulator function combining previous result with new value
 * @return signal of accumulated values
 */
fun <T> Signal<T>.runningReduce(accumulator: (acc: T, value: T) -> T): Signal<T> =
    ScanSignal(this, first = { it }, accumulator = accumulator)

/**
 * Emits pairs of consecutive values (previous, current).
 *
 * Useful for detecting changes or computing deltas.
 *
 * @return signal of consecutive value pairs
 */
fun <T> Signal<T>.pairwise(): Signal<Pair<T, T>> =
    PairwiseSignal(this)

/**
 * Flattens a nested Signal<Signal<T>> to Signal<T>.
 *
 * When the outer signal changes, switches to the new inner signal.
 * Similar to RxJS switchMap or Kotlin's flatMapLatest.
 *
 * @return flattened signal
 */
fun <T> Signal<Signal<T>>.flatten(): Signal<T> =
    FlattenSignal(this)

/**
 * Maps to an inner signal and flattens.
 *
 * Combines map and flatten. When source changes, maps to new signal
 * and switches to it, unsubscribing from the previous.
 *
 * @param transform function returning a signal for each source value
 * @return flattened mapped signal
 */
fun <S, R> Signal<S>.flatMap(transform: (S) -> Signal<R>): Signal<R> =
    map(transform).flatten()

/**
 * Alias for flatMap - switches to new signal on each emission.
 */
fun <S, R> Signal<S>.switchMap(transform: (S) -> Signal<R>): Signal<R> = flatMap(transform)

/**
 * Starts with this signal's current value, even if it fails [predicate].
 * Subsequent non-matching values leave the last accepted value unchanged.
 *
 * @param predicate filter condition
 * @return filtered signal
 */
fun <T> Signal<T>.filter(predicate: (T) -> Boolean): Signal<T> =
    FilteredSignal(this, predicate)

/**
 * Filters values by runtime type. For a parameterized type such as `List<String>`
 * validate the elements separately before trusting data from an untyped source.
 *
 * @return signal of values matching the type
 * @throws IllegalStateException if the initial value is not an instance of [R]
 */
inline fun <reified R> Signal<*>.filterIsInstance(): Signal<R> =
    filter { it is R }.map {
        check(it is R) { "filterIsInstance requires an initial value of the requested type" }
        it
    }

/**
 * Only emits when the selected key changes.
 *
 * @param keySelector function to extract comparison key
 * @return signal that only updates when key changes
 */
fun <T, K> Signal<T>.distinctUntilChangedBy(keySelector: (T) -> K): Signal<T> =
    DistinctBySignal(this, keySelector)

/**
 * Signals already implement distinctUntilChanged, so this is a no-op.
 */
fun <T> Signal<T>.distinctUntilChanged(): Signal<T> = this

/**
 * Executes [action] for the initial value and each changed value observed by this signal.
 * Concurrent reads of the same revision do not repeat the action. Unobserved writes can coalesce.
 *
 * Useful for logging, debugging, or triggering external actions.
 *
 * @param action side effect to execute
 * @return the same signal value unchanged
 */
fun <T> Signal<T>.onEach(action: (T) -> Unit): Signal<T> = OnEachSignal(this, action)

/**
 * Alias for onEach - taps into the signal for side effects.
 */
fun <T> Signal<T>.tap(action: (T) -> Unit): Signal<T> = onEach(action)

/**
 * Explicitly print each value for debugging, including the initial value.
 * Use the formatter overload when values may contain sensitive fields.
 */
fun <T> Signal<T>.log(prefix: String = "Signal"): Signal<T> = log(prefix) { it.toString() }

/** Print one bounded line per result. Only [format] chooses the value's diagnostic text. */
fun <T> Signal<T>.log(prefix: String = "Signal", format: (T) -> String): Signal<T> = onEach {
    println("${prefix.logField(128)}: ${format(it).logField(1024)}")
}

private fun String.logField(limit: Int): String = buildString {
    for (c in this@logField) {
        val escaped = when (c) {
            '\n' -> "\\n"
            '\r' -> "\\r"
            '\t' -> "\\t"
            in '\u0000'..'\u001f', in '\u007f'..'\u009f', '\u2028', '\u2029' ->
                "\\u" + c.code.toString(16).padStart(4, '0')
            else -> null
        }
        if (length + (escaped?.length ?: 1) > limit) {
            if (lastOrNull()?.isHighSurrogate() == true) deleteAt(lastIndex)
            append('…')
            break
        }
        if (escaped == null) append(c) else append(escaped)
    }
}

/**
 * Maps this signal's values to their string representation.
 */
fun <S> Signal<S>.mapToString(): Signal<String> = map { it.toString() }

/**
 * Returns true if this signal's value equals other's.
 */
infix fun <T> Signal<T>.eq(other: Signal<T>): Signal<Boolean> =
    combine(this, other) { a, b -> a == b }

/**
 * Returns true if this signal's value does not equal other's.
 */
infix fun <T> Signal<T>.neq(other: Signal<T>): Signal<Boolean> =
    combine(this, other) { a, b -> a != b }

/** Compare against a fixed value. The signal overload observes both operands. */
infix fun <T> Signal<T>.eq(other: T): Signal<Boolean> = map { it == other }

infix fun <T> Signal<T>.neq(other: T): Signal<Boolean> = map { it != other }
