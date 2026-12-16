package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import kotlin.test.*

class LifecycleAuditTest {
    @Test
    fun delegatedFailuresAndSameValueRecoveryReachAllDescendants() {
        val x = mutableSignalOf(1)
        val checked = x.map { if (it == 0) error("bad") else 12 / it }
        val facade = object : Signal<Int> by checked {}
        val direct = facade.map { it }
        val child = direct.map { it + 1 }
        val first = mutableListOf<Int?>()
        val second = mutableListOf<Int?>()
        direct.subscribe { first.add(it.getOrNull()) }
        child.subscribe { second.add(it.getOrNull()) }
        x.value = 0
        assertTrue(runCatching { child.value }.isFailure)
        x.value = 1
        x.value = 2
        assertEquals(listOf(12, null, 12, 6), first)
        assertEquals(listOf(13, null, 13, 7), second)
    }

    private class External(
        private val failure: Throwable? = null,
        private val cancelFailure: Throwable? = null,
        private val source: Signal<Int> = mutableSignalOf(1)
    ) : Signal<Int> by source {
        var observers = 0

        override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
            failure?.let { throw it }
            val cancel = source.subscribe(listener)
            observers++
            return {
                cancel()
                observers--
                cancelFailure?.let { throw it }
            }
        }
    }

    @Test
    fun closeAttemptsAllDisposalsExactlyOnce() {
        val failure = IllegalStateException("cleanup")
        val a = External(cancelFailure = failure)
        val b = External()
        val both = combine(a, b) { x, y -> x + y }
        both.subscribe {}
        assertEquals(1 to 1, a.observers to b.observers)
        assertSame(failure, assertFails { both.close() })
        both.close()
        assertTrue(both.isClosed)
        assertEquals(0 to 0, a.observers to b.observers)
    }

    @Test
    fun partialSetupReleasesAllEdgesAndPreservesOriginalError() {
        val setup = IllegalStateException("subscribe")
        val cleanup = IllegalStateException("cleanup")
        val a = External(cancelFailure = cleanup)
        val b = External()
        val c = External(failure = setup)
        val combined = combine(a, b, c) { x, y, z -> x + y + z }
        val failure = assertFails { combined.subscribe {} }
        assertSame(setup, failure)
        assertSame(cleanup, failure.suppressedExceptions.single())
        assertEquals(0 to 0, a.observers to b.observers)
    }

    @Test
    fun displayDoesNotReadValuesOrRunClosedEffects() {
        val source = mutableSignalOf("syntheticA")
        val actions = mutableListOf<String>()
        val tapped = source.onEach { actions.add(it) }
        val mapped = tapped.map { it }
        tapped.close()
        source.value = "syntheticB"
        assertFalse(source.toString().contains("synthetic"))
        assertFalse(mapped.toString().contains("synthetic"))
        assertEquals("syntheticB", mapped.value)
        assertEquals("syntheticB", tapped.value)
        assertEquals(listOf("syntheticA"), actions)
        val failed = source.map { check(it != "syntheticC"); it }
        source.value = "syntheticC"
        assertTrue(runCatching { failed.value }.isFailure)
        assertTrue(failed.toString().contains("MappedSignal"))
    }

    @Test
    fun implicitDisplayDoesNotInvokeApplicationFormatting() {
        val data = object { override fun toString(): String = error("private payload") }
        val source = mutableSignalOf<Any>(data)
        val view = source.map { it }
        val bound = bindableMutableSignalOf(initialSignal = source)
        listOf(signalOf(data), source, view, bound).forEach {
            assertTrue(it.toString().contains("isClosed=false"))
        }
        var formatted = 0
        val debug = source.log("test") { formatted++; "redacted" }
        debug.close()
        source.value = object { override fun toString(): String = error("private payload") }
        debug.value
        assertEquals(1, formatted)
    }
}
