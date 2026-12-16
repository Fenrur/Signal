@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/** Use range bounds directly, without iterating or materializing the progression. */
@JvmName("containsCharRange")
fun Signal<CharRange>.contains(value: Char): Signal<Boolean> = map { value in it }

@JvmName("containsCharRangeSignal")
fun Signal<CharRange>.contains(value: Signal<Char>): Signal<Boolean> =
    combine(this, value) { range, element -> element in range }

@JvmName("stepCharRange")
infix fun Signal<CharRange>.step(step: Int): Signal<CharProgression> = map { it step step }

@JvmName("reversedCharRange")
fun Signal<CharRange>.reversed(): Signal<CharProgression> = map { it.reversed() }
