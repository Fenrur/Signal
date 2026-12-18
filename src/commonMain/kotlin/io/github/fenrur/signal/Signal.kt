package io.github.fenrur.signal

import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

/**
 * A read-only reactive signal that holds a value and notifies subscribers when it changes.
 *
 * Signals are the core primitive for reactive state management. They can be:
 * - Read via [value] property
 * - Subscribed to via [subscribe] method
 * - Used as Kotlin property delegates
 * - Closed when no longer needed
 *
 * ## Reading and observing state
 *
 * A validation pass reuses the same input snapshot on every path of a diamond.
 * Each subscriber receives the current result followed by distinct results.
 * Updates made during [batch] or overlapping writes may coalesce. Separate
 * property reads can observe different revisions. Use a combined signal for
 * values that must be evaluated together.
 *
 * Concurrent registration, cancellation and writes are supported. Each
 * subscription serializes its own callbacks. There is no thread affinity or
 * lock-free guarantee. Keep transformations pure as validation can retry.
 *
 * ## Failures and closure
 *
 * A failed computation throws on read and is delivered as [Result.failure]
 * to observers. A later successful result can recover. If the listener throws
 * on its first delivery, its subscription is cancelled. An immediate failure
 * propagates to the caller. A deferred failure after [subscribe] returns is
 * isolated. Subsequent listener failures leave the subscription active.
 *
 * [close] detaches upstream subscriptions and stops new delivery. A callback
 * already in flight can finish. Closing does not wait for concurrent writers.
 *
 * @param T the type of value held by the signal
 */
interface Signal<out T> : AutoCloseable, ReadOnlyProperty<Any?, T> {

    /**
     * The current value of the signal.
     */
    val value: T

    /**
     * Subscribes to changes in this signal.
     *
     * A signal with a current result calls the listener immediately, then
     * delivers distinct changes. A publisher adapter without an initial
     * value can defer its first callback until an item or failure arrives.
     * Reading [value] while waiting throws [IllegalStateException].
     *
     * @param listener the callback to invoke on value changes or errors
     * @return a function to unsubscribe from this signal
     */
    fun subscribe(listener: SubscribeListener<T>): UnSubscriber

    /**
     * Returns true if this signal has been closed.
     */
    val isClosed: Boolean

    /**
     * Allows using this signal as a Kotlin property delegate.
     *
     * Example:
     * ```kotlin
     * val count by mySignal
     * println(count) // reads the current value
     * ```
     */
    override fun getValue(thisRef: Any?, property: KProperty<*>): T = value
}
