@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/** Use range bounds directly, without iterating or materializing the progression. */
@JvmName("containsLongRange")
fun Signal<LongRange>.contains(value: Long): Signal<Boolean> = map { value in it }

@JvmName("containsLongRangeSignal")
fun Signal<LongRange>.contains(value: Signal<Long>): Signal<Boolean> =
    combine(this, value) { range, element -> element in range }

@JvmName("stepLongRange")
infix fun Signal<LongRange>.step(step: Long): Signal<LongProgression> = map { it step step }

@JvmName("reversedLongRange")
fun Signal<LongRange>.reversed(): Signal<LongProgression> = map { it.reversed() }
