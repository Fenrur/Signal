@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/** Use range bounds directly, without iterating or materializing the progression. */
@JvmName("containsUIntRange")
fun Signal<UIntRange>.contains(value: UInt): Signal<Boolean> = map { value in it }

@JvmName("containsUIntRangeSignal")
fun Signal<UIntRange>.contains(value: Signal<UInt>): Signal<Boolean> =
    combine(this, value) { range, element -> element in range }

@JvmName("stepUIntRange")
infix fun Signal<UIntRange>.step(step: Int): Signal<UIntProgression> = map { it step step }

@JvmName("reversedUIntRange")
fun Signal<UIntRange>.reversed(): Signal<UIntProgression> = map { it.reversed() }
