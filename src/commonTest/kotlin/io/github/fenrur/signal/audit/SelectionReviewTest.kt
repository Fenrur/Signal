package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import kotlin.test.*

class SelectionReviewTest {
    private class Counted(private val live: Signal<Int>) : Signal<Int> by live {
        var opens = 0
        var closes = 0
        override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
            val stop = live.subscribe(listener)
            opens++
            return { stop(); closes++ }
        }
    }

    private fun keepUntilReady(subscriptionFailure: Boolean) {
        val valid = Counted(signalOf(7))
        val failed = object : Signal<Int> by signalOf(9) {
            override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber = error("not ready")
        }
        val selection = mutableSignalOf(0)
        val view = selection.switchMap {
            if (it == 0) valid
            else if (subscriptionFailure) failed
            else error("not ready")
        }
        val events = mutableListOf<Int?>()
        val stop = view.subscribe { events += it.getOrNull() }
        selection.value = 1
        val activeWhileRejected = valid.opens - valid.closes
        selection.value = 0
        stop()
        assertEquals(listOf(7, null, 7), events)
        assertEquals(valid.opens, valid.closes)
        assertEquals(1 to 1, activeWhileRejected to valid.opens)
    }
    @Test fun keepWhenSubscriptionFails() = keepUntilReady(true)
    @Test fun keepWhenSelectorFails() = keepUntilReady(false)

    @Test fun unusedUnboundFallbackDoesNotPreventAValidValue() {
        val main = mutableSignalOf<Int?>(7)
        val fallback = bindableSignalOf<Int>()
        val display = main.orElse(fallback)
        assertEquals(7, display.value)
    }

    private class Row(val id: Int, val label: String) {
        override fun equals(other: Any?) = other is Row && other.id == id
        override fun hashCode() = id
    }

    private fun equalReplacement(delegate: Boolean) {
        val input = bindableSignalOf(initialValue = Row(1, "old"))
        val facade: Signal<Row> = if (delegate) object : Signal<Row> by input {} else input
        val label = facade.map { it.label }
        assertEquals("old", label.value)
        input.bindTo(signalOf(Row(1, "new")))
        assertEquals("new", facade.value.label)
        assertEquals("new", label.value)
    }
    @Test fun directReadAfterReplacement() = equalReplacement(false)
    @Test fun delegatedReadAfterReplacement() = equalReplacement(true)
}
