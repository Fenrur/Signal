@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/** Use range bounds directly, without iterating or materializing the progression. */
@JvmName("containsULongRange")
fun Signal<ULongRange>.contains(value: ULong): Signal<Boolean> = map { value in it }

@JvmName("containsULongRangeSignal")
fun Signal<ULongRange>.contains(value: Signal<ULong>): Signal<Boolean> =
    combine(this, value) { range, element -> element in range }

@JvmName("stepULongRange")
infix fun Signal<ULongRange>.step(step: Long): Signal<ULongProgression> = map { it step step }

@JvmName("reversedULongRange")
fun Signal<ULongRange>.reversed(): Signal<ULongProgression> = map { it.reversed() }
