@file:JvmName("SignalsJvm")

package io.github.fenrur.signal

import io.github.fenrur.signal.impl.*
import org.reactivestreams.Publisher

// =============================================================================
// JDK FLOW INTEGRATION (Java 17+)
// =============================================================================

/**
 * Creates a [FlowSignal] from a Java [java.util.concurrent.Flow.Publisher].
 * Subscribe to start the publisher. Immediate reads require a first item.
 * Empty completion is retained as a [NoSuchElementException].
 *
 * For numeric publishers, name `initial` or `request` when passing one integer.
 *
 * @param request number of items to request from the publisher
 * @return a signal backed by the publisher
 */
fun <T> java.util.concurrent.Flow.Publisher<T>.asJdkPublisher(request: Long = Long.MAX_VALUE): FlowSignal<T> =
    FlowSignal.withoutInitial(this, request)

/**
 * Creates a [FlowSignal] from a Java [java.util.concurrent.Flow.Publisher] (JDK 17+) with an initial value.
 *
 * For numeric publishers, name `initial` or `request` when passing one integer.
 *
 * @param initial the initial value before the publisher emits
 * @param request number of items to request from the publisher
 * @return a signal backed by the publisher
 */
fun <T> java.util.concurrent.Flow.Publisher<T>.asJdkPublisher(initial: T, request: Long = Long.MAX_VALUE): FlowSignal<T> =
    FlowSignal.withInitial(this, initial, request)

// =============================================================================
// REACTIVE STREAMS INTEGRATION
// =============================================================================

/**
 * Converts this [Signal] to a Reactive Streams [Publisher].
 *
 * The first positive request samples the current value. Later changes with
 * no outstanding demand are dropped. [SignalPublisher] bounds pending delivery.
 *
 * @return a Publisher that emits signal values
 */
fun <T> Signal<T>.asReactiveStreamsPublisher(): Publisher<T> = SignalPublisher(this)

/**
 * Creates a [ReactiveStreamsSignal] from a Reactive Streams [Publisher].
 * Subscribe to start the publisher. Immediate reads require a first item.
 * Empty completion is retained as a [NoSuchElementException].
 *
 * For numeric publishers, name `initial` or `request` when passing one integer.
 *
 * @param request number of items to request from the publisher
 * @return a signal backed by the publisher
 */
fun <T> Publisher<T>.asSignal(request: Long = Long.MAX_VALUE): ReactiveStreamsSignal<T> =
    ReactiveStreamsSignal.withoutInitial(this, request)

/**
 * Creates a [ReactiveStreamsSignal] from a Reactive Streams [Publisher] with an initial value.
 *
 * For numeric publishers, name `initial` or `request` when passing one integer.
 *
 * @param initial the initial value before the publisher emits
 * @param request number of items to request from the publisher
 * @return a signal backed by the publisher
 */
fun <T> Publisher<T>.asSignal(initial: T, request: Long = Long.MAX_VALUE): ReactiveStreamsSignal<T> =
    ReactiveStreamsSignal.withInitial(this, initial, request)

// Give a single actionable diagnostic when an integer could be interpreted
// as either the initial element or the number of items to request.
private const val AMBIGUOUS_NUMBER =
    "Use initial = ... for an initial element or request = ... for upstream demand."

@Deprecated(AMBIGUOUS_NUMBER, level = DeprecationLevel.ERROR)
@kotlin.jvm.JvmSynthetic
@JvmName("rejectAmbiguousJdkNumber")
fun java.util.concurrent.Flow.Publisher<out Number>.asJdkPublisher(ambiguous: Long): Nothing =
    error(AMBIGUOUS_NUMBER)

@Deprecated(AMBIGUOUS_NUMBER, level = DeprecationLevel.ERROR)
@kotlin.jvm.JvmSynthetic
@JvmName("rejectAmbiguousReactiveNumber")
fun Publisher<out Number>.asSignal(ambiguous: Long): Nothing =
    error(AMBIGUOUS_NUMBER)
