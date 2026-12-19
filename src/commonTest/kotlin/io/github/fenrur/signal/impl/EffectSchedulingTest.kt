package io.github.fenrur.signal.impl

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertSame

class EffectSchedulingTest {
    @Test
    fun coalescesPendingWorkButAllowsReschedulingDuringExecution() {
        var executions = 0
        val effect = object : CoalescedEffect() {
            override fun run() {
                executions++
                if (executions == 1) repeat(2) { SignalGraph.scheduleEffect(this) }
            }
        }
        batch {
            repeat(2) { SignalGraph.scheduleEffect(effect) }
            assertEquals(0, executions)
        }
        assertEquals(2, executions)
    }

    @Test
    fun repeatedFailuresKeepTheFirstCauseAndDoNotPreventCompletion() {
        val first = IllegalStateException("shared")
        val second = IllegalArgumentException("other")
        val ran = mutableListOf<Int>()
        fun schedule(index: Int, failure: Throwable? = null) {
            SignalGraph.scheduleEffect(object : EffectNode {
                override fun markPending() = true
                override fun execute() {
                    ran.add(index)
                    if (failure != null) throw failure
                }
            })
        }
        val caught = assertFails {
            batch {
                schedule(1, first)
                schedule(2, first)
                schedule(3, second)
                schedule(4)
            }
        }
        assertEquals(listOf(1, 2, 3, 4), ran)
        assertSame(first, caught)
        assertSame(second, caught.suppressedExceptions.single())
    }
}
