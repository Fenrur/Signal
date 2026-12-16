@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/** Converts every value using Kotlin’s Number.toByte(). */
@JvmName("toByteNumber")
fun Signal<Number>.toByte(): Signal<Byte> = map { it.toByte() }

/** Converts every value using Kotlin’s Number.toShort(). */
@JvmName("toShortNumber")
fun Signal<Number>.toShort(): Signal<Short> = map { it.toShort() }

/** Converts every value using Kotlin’s Number.toInt(). */
@JvmName("toIntNumber")
fun Signal<Number>.toInt(): Signal<Int> = map { it.toInt() }

/** Converts every value using Kotlin’s Number.toLong(). */
@JvmName("toLongNumber")
fun Signal<Number>.toLong(): Signal<Long> = map { it.toLong() }

/** Converts every value using Kotlin’s Number.toFloat(). */
@JvmName("toFloatNumber")
fun Signal<Number>.toFloat(): Signal<Float> = map { it.toFloat() }

/** Converts every value using Kotlin’s Number.toDouble(). */
@JvmName("toDoubleNumber")
fun Signal<Number>.toDouble(): Signal<Double> = map { it.toDouble() }
