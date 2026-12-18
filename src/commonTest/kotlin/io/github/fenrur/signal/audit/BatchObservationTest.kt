package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.withLatestFrom
import kotlin.test.Test
import kotlin.test.assertEquals

class BatchObservationTest {
    private fun delegatedProjection(fail: Boolean) {
        val source = mutableSignalOf(1)
        val alias = object : Signal<Int> by source {}
        val failure = IllegalStateException("intermediate value")
        val mapped = alias.map { if (fail && it == 2) throw failure else it }
        val early = mutableListOf<Result<Int>>()
        val late = mutableListOf<Result<Int>>()
        val stop = mapped.subscribe { early.add(it) }
        val cancel = batch {
            source.value = 2
            val remove = mapped.subscribe { late.add(it) }
            source.value = 1
            remove
        }
        val initial = if (fail) Result.failure(failure) else Result.success(2)
        assertEquals(listOf(initial, Result.success(1)), late)
        source.value = 3
        stop()
        cancel()
        assertEquals(listOf(Result.success(1), Result.success(3)), early)
        assertEquals(listOf(initial) + early, late)
    }

    @Test fun lateObserverSeesTheReturnFromADelegatedValue() = delegatedProjection(false)
    @Test fun lateObserverRecoversFromADelegatedFailure() = delegatedProjection(true)

    private fun nested(projected: Boolean) {
        val primary = mutableSignalOf(1)
        val secondary = mutableSignalOf(10)
        val inner = primary.withLatestFrom(secondary) { a, b -> a + b }
        val input = if (projected) inner.map { it } else inner
        val outer = input.withLatestFrom(signalOf(100)) { a, b -> a + b }
        val early = mutableListOf<Result<Int>>()
        val late = mutableListOf<Result<Int>>()
        val stop = outer.subscribe { early.add(it) }
        val cancel = batch {
            secondary.value = 20
            val remove = outer.subscribe { late.add(it) }
            secondary.value = 30
            remove
        }
        assertEquals(listOf(Result.success(121)), late)
        primary.value = 2
        stop()
        cancel()
        assertEquals(listOf(111, 132), early.map { it.getOrThrow() })
        assertEquals(listOf(121, 132), late.map { it.getOrThrow() })
    }

    @Test fun nestedSecondaryDoesNotTriggerALateSubscriber() = nested(false)
    @Test fun projectingTheInnerSamplerDoesNotChangeItsTrigger() = nested(true)
}
