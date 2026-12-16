@file:JvmName("PeriodSignalExtensions")

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import java.time.Period

operator fun Signal<Period>.plus(other: Signal<Period>): Signal<Period> =
    combine(this, other) { value, amount -> value.plus(amount) }

operator fun Signal<Period>.plus(other: Period): Signal<Period> = map { it.plus(other) }

operator fun Signal<Period>.minus(other: Signal<Period>): Signal<Period> =
    combine(this, other) { value, amount -> value.minus(amount) }

operator fun Signal<Period>.minus(other: Period): Signal<Period> = map { it.minus(other) }

fun Signal<Period>.years(): Signal<Int> = map { it.years }

fun Signal<Period>.months(): Signal<Int> = map { it.months }

fun Signal<Period>.days(): Signal<Int> = map { it.days }

fun Signal<Period>.toTotalMonths(): Signal<Long> = map { it.toTotalMonths() }

fun Signal<Period>.normalized(): Signal<Period> = map { it.normalized() }

fun Signal<Period>.isNegative(): Signal<Boolean> = map { it.isNegative }

fun Signal<Period>.isZero(): Signal<Boolean> = map { it.isZero }

operator fun Signal<Period>.unaryMinus(): Signal<Period> = map { it.negated() }

operator fun Signal<Period>.times(factor: Signal<Int>): Signal<Period> =
    combine(this, factor) { value, n -> value.multipliedBy(n) }

operator fun Signal<Period>.times(factor: Int): Signal<Period> = map { it.multipliedBy(factor) }
