package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import kotlin.test.*

class BranchesReviewTest {
    @Test fun rejectedWriteFollowedBySameValidWriteRecoversLateObserver() {
        val raw = mutableSignalOf(1)
        val primary = raw.bimap({ it.toString() }, { it.toInt() })
        val sample = primary.withLatestFrom(signalOf(10)) { a, b -> a.toInt() + b }
        val early = mutableListOf<Int?>()
        val late = mutableListOf<Int?>()
        val stop = sample.subscribe { early += it.getOrNull() }
        val finish = batch {
            assertFailsWith<NumberFormatException> { primary.value = "bad" }
            val cancel = sample.subscribe { late += it.getOrNull() }
            primary.value = "1"
            cancel
        }
        finish()
        stop()
        assertEquals(11, sample.value)
        assertEquals(listOf<Int?>(11), early)
        assertEquals(listOf(null, 11), late)
    }

    private fun fallbackCase(alias: Boolean) {
        val raw = mutableSignalOf(5)
        val fallback = raw.map { if (it == 0) error("fallback unavailable") else 100 / it }
        val main = mutableSignalOf<Int?>(7)
        val view = if (alias) main.orElse(fallback) else main.orDefault(fallback)
        val events = mutableListOf<Int?>()
        val cancel = view.subscribe { events += it.getOrNull() }
        raw.value = 0
        main.value = 8
        main.value = null
        main.value = 9
        raw.value = 4
        cancel()
        assertEquals(listOf(7, 8, null, 9), events)
    }
    @Test fun orDefaultIgnoresAnUnneededFailure() = fallbackCase(false)
    @Test fun orElseIgnoresAnUnneededFailure() = fallbackCase(true)

    @Test fun resolvedSelectionReachesExistingObserversWhenRead() {
        val initial = signalOf(1)
        var attempts = 0
        val transient = object : Signal<Int> by signalOf(2) {
            override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
                if (++attempts == 1) error("not ready")
                listener(Result.success(2))
                return {}
            }
        }
        val selector = mutableSignalOf<Signal<Int>>(initial)
        val view = selector.flatten()
        val events = mutableListOf<Int?>()
        val cancel = view.subscribe { events += it.getOrNull() }
        selector.value = transient
        assertEquals(2, view.value)
        assertEquals(2, attempts)
        cancel()
        assertEquals(listOf(1, null, 2), events)
    }
}
