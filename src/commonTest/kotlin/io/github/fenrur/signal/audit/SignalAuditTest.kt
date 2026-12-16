package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class SignalAuditTest {
    @Test
    fun selfRemovalDoesNotSkipTheNextSubscriber() {
        val x = mutableSignalOf(0)
        var stop: UnSubscriber? = null
        stop = x.subscribe { if (it.getOrThrow() == 1) stop?.invoke() }
        val events = mutableListOf<Int>()
        x.subscribe { events.add(it.getOrThrow()) }
        x.value = 1
        x.value = 2
        assertEquals(listOf(0, 1, 2), events.toList())
    }

    @Test
    fun stateFlowColdReadIsCurrent() = runTest {
        val backing = MutableStateFlow(1)
        val readOnly: StateFlow<Int> = backing
        val x = readOnly.asSignal(backgroundScope)
        val twice = x.map { it * 2 }
        try {
            backing.value = 2
            testScheduler.runCurrent()
            assertEquals(2, x.value)
            assertEquals(4, twice.value)
        } finally {
            twice.close()
            x.close()
        }
    }

    @Test
    fun onlyReadOnlyViewCanBeWidened() {
        val strings: BindableSignal<String> = bindableSignalOf("text")
        // BindableSignal is invariant. Only its read-only view can be widened.
        val view: Signal<Any> = strings
        strings.bindTo(signalOf("update"))
        assertEquals("update", view.value)
    }

    @Test
    fun signalOfShouldBeImmutable() {
        val x = signalOf(42)
        val proxy = bindableMutableSignalOf<Int>()
        assertFalse(x is MutableSignal<*>)
        assertFailsWith<IllegalArgumentException> { proxy.bindTo(x) }
        assertFalse(proxy.isBound())
        assertEquals(42, x.value)
    }

    @Test
    fun detectCycleThroughMapBeforeBinding() {
        val x = bindableSignalOf(initialValue = 1)
        val next = x.map { it + 1 }
        assertTrue(BindableSignal.wouldCreateCycle(x, next), "x would depend on map(x)")
    }

    @Test
    fun delegatedSignalPropagatesSuccesses() {
        val source = mutableSignalOf(0)
        val facade = object : Signal<Int> by source {}
        val events = mutableListOf<Int>()
        val mapped = facade.map { it + 10 }
        mapped.subscribe { events.add(it.getOrThrow()) }
        source.value = 1
        assertEquals(11, mapped.value)
        assertEquals(listOf(10, 11), events.toList())
    }
}
