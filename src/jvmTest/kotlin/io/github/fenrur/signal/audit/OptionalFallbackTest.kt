package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import java.util.Optional
import kotlin.test.*

class OptionalFallbackTest {
    @Test fun presentWhileFallbackFails() {
        val raw = mutableSignalOf(5)
        val fallback = raw.map { if (it == 0) error("fallback unavailable") else 100 / it }
        val main = mutableSignalOf(Optional.of(7))
        val view: Signal<Int> = main.orElse(fallback)
        val events = mutableListOf<Int?>()
        val stop = view.subscribe { events += it.getOrNull() }
        try {
            raw.value = 0
            main.value = Optional.of(8)
            main.value = Optional.empty()
            main.value = Optional.of(9)
            raw.value = 4
            assertEquals(listOf(7, 8, null, 9), events)
        } finally { stop() }
    }

    @Test fun absentUsesFallback() {
        val main = mutableSignalOf(Optional.empty<Int>())
        val default = mutableSignalOf(4)
        val view: Signal<Int> = main.orElse(default)
        assertEquals(4, view.value)
        default.value = 9
        assertEquals(9, view.value)
    }
}
