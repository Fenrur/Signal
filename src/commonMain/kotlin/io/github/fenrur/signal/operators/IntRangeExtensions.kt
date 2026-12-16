@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/** Use range bounds directly, without iterating or materializing the progression. */
@JvmName("containsIntRange")
fun Signal<IntRange>.contains(value: Int): Signal<Boolean> = map { value in it }

@JvmName("containsIntRangeSignal")
fun Signal<IntRange>.contains(value: Signal<Int>): Signal<Boolean> =
    combine(this, value) { range, element -> element in range }

@JvmName("stepIntRange")
infix fun Signal<IntRange>.step(step: Int): Signal<IntProgression> = map { it step step }

@JvmName("reversedIntRange")
fun Signal<IntRange>.reversed(): Signal<IntProgression> = map { it.reversed() }
