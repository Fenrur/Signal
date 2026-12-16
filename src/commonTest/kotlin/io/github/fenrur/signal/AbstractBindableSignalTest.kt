package io.github.fenrur.signal

import io.github.fenrur.signal.impl.DefaultMutableSignal
import kotlin.test.*

/**
 * Abstract base class for testing BindableSignal implementations.
 * Contains non-threading tests that can run on all platforms.
 *
 * @param S The type of bindable signal being tested
 */
abstract class AbstractBindableSignalTest<S : BindingView<Int>> {

    protected abstract fun createUnboundSignal(): S

    protected abstract fun createSignal(source: Signal<Int>): S

    protected abstract fun createSignal(source: Signal<Int>, takeOwnership: Boolean): S

    protected fun createMutableSource(initial: Int): DefaultMutableSignal<Int> =
        DefaultMutableSignal(initial)

    protected abstract fun bindTo(signal: S, source: Signal<Int>)

    protected abstract fun wouldCreateCycle(signal: S, target: Signal<Int>): Boolean

    // ==================== Unbound state tests ====================

    @Test
    fun `unbound signal throws on value access`() {
        val signal = createUnboundSignal()

        assertFailsWith<IllegalStateException> { signal.value }
    }

    // ==================== bindTo tests ====================

    @Test
    fun `bindTo changes the underlying signal`() {
        val source1 = createMutableSource(10)
        val source2 = createMutableSource(20)
        val signal = createSignal(source1)

        assertEquals(10, signal.value)

        bindTo(signal, source2)

        assertEquals(20, signal.value)
    }

    @Test
    fun `bindTo notifies subscribers with new value`() {
        val source1 = createMutableSource(10)
        val source2 = createMutableSource(20)
        val signal = createSignal(source1)
        val values = mutableListOf<Int>()

        signal.subscribe { it.onSuccess { v -> values.add(v) } }
        values.clear()

        bindTo(signal, source2)

        assertTrue(values.contains(20))
    }

    @Test
    fun `changes to new source are propagated`() {
        val source1 = createMutableSource(10)
        val source2 = createMutableSource(20)
        val signal = createSignal(source1)
        val values = mutableListOf<Int>()

        signal.subscribe { it.onSuccess { v -> values.add(v) } }
        bindTo(signal, source2)
        values.clear()

        source2.value = 30

        assertTrue(values.contains(30))
        assertEquals(30, signal.value)
    }

    @Test
    fun `changes to old source are not propagated after rebind`() {
        val source1 = createMutableSource(10)
        val source2 = createMutableSource(20)
        val signal = createSignal(source1)
        val values = mutableListOf<Int>()

        signal.subscribe { it.onSuccess { v -> values.add(v) } }
        bindTo(signal, source2)
        values.clear()

        source1.value = 100

        assertFalse(values.contains(100))
        assertEquals(20, signal.value)
    }

    @Test
    fun `a rejected subscription preserves the previous binding and ownership`() {
        val old = createMutableSource(1)
        val proxy = createSignal(old, takeOwnership = true)
        val view: BindingView<Any> = proxy
        val seen = mutableListOf<Result<Int>>()
        proxy.subscribe { seen.add(it) }
        val refusal = IllegalStateException("subscription refused")
        val incoming = object : MutableSignal<Int> by createMutableSource(20) {
            override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
                assertSame(old, view.currentSignal())
                listener(Result.failure(refusal))
                old.value = 2
                throw refusal
            }
        }

        assertSame(refusal, assertFails { bindTo(proxy, incoming) })
        assertSame(old, view.currentSignal())
        assertFalse(old.isClosed)
        old.value = 3
        assertEquals(listOf(1, 2, 3).map { Result.success(it) }, seen)
        proxy.close()
        assertTrue(old.isClosed)
        assertFalse(incoming.isClosed)
    }

    @Test
    fun `a failed first binding preserves an unbound subscription`() {
        val proxy = createUnboundSignal()
        val seen = mutableListOf<Result<Int>>()
        proxy.subscribe { seen.add(it) }
        val incoming = object : MutableSignal<Int> by createMutableSource(20) {
            override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber = error("subscription refused")
        }

        assertFailsWith<IllegalStateException> { bindTo(proxy, incoming) }
        assertFalse(proxy.isBound())
        assertTrue(seen.single().isFailure)
        val source = createMutableSource(1)
        bindTo(proxy, source)
        source.value = 2
        assertEquals(listOf(1, 2), seen.drop(1).map { it.getOrThrow() })
    }

    @Test
    fun `a rejected subscription cannot undo a reentrant successful switch`() {
        val old = createMutableSource(1)
        val proxy = createSignal(old, takeOwnership = true)
        val seen = mutableListOf<Int>()
        proxy.subscribe { seen.add(it.getOrThrow()) }
        val winner = createMutableSource(3)
        val incoming = object : MutableSignal<Int> by createMutableSource(2) {
            override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
                bindTo(proxy, winner)
                error("subscription refused")
            }
        }

        assertFailsWith<IllegalStateException> { bindTo(proxy, incoming) }
        assertSame(winner, proxy.currentSignal())
        assertTrue(old.isClosed)
        winner.value = 4
        assertEquals(listOf(1, 3, 4), seen)
        proxy.close()
        assertTrue(winner.isClosed)
        assertFalse(incoming.isClosed)
    }

    @Test
    fun `close during subscription releases the prepared edge without taking ownership`() {
        val old = createMutableSource(1)
        val proxy = createSignal(old, takeOwnership = true)
        proxy.subscribe { }
        val source = createMutableSource(2)
        val incoming = object : MutableSignal<Int> by source {
            override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
                val cancel = source.subscribe(listener)
                proxy.close()
                return cancel
            }
        }

        bindTo(proxy, incoming)
        assertTrue(proxy.isClosed)
        assertNull(proxy.currentSignal())
        assertTrue(old.isClosed)
        assertFalse(source.hasObservers)
        assertFalse(incoming.isClosed)
    }

    private class FaultyCleanup(
        private val backing: MutableSignal<Int> = DefaultMutableSignal(1)
    ) : MutableSignal<Int> by backing {
        val disconnectFailure = IllegalStateException("disconnect")
        val closeFailure = IllegalStateException("close")

        override fun subscribe(listener: SubscribeListener<Int>): UnSubscriber {
            val cancel = backing.subscribe(listener)
            return {
                cancel()
                throw disconnectFailure
            }
        }

        override fun close() {
            backing.close()
            throw closeFailure
        }
    }

    @Test
    fun `failed cleanup leaves the new binding live and closes the old source`() {
        val old = FaultyCleanup()
        val proxy = createSignal(old, takeOwnership = true)
        val seen = mutableListOf<Int>()
        proxy.subscribe { seen.add(it.getOrThrow()) }
        val incoming = createMutableSource(2)

        val failure = assertFails { bindTo(proxy, incoming) }
        assertSame(old.disconnectFailure, failure)
        assertSame(old.closeFailure, failure.suppressedExceptions.single())
        assertTrue(old.isClosed)
        assertSame(incoming, proxy.currentSignal())
        incoming.value = 3
        assertEquals(listOf(1, 2, 3), seen)
        proxy.close()
        assertTrue(incoming.isClosed)
    }

    @Test
    fun `close attempts both disconnection and owned closure exactly once`() {
        val old = FaultyCleanup()
        val proxy = createSignal(old, takeOwnership = true)
        proxy.subscribe { }

        val failure = assertFails { proxy.close() }
        assertSame(old.disconnectFailure, failure)
        assertSame(old.closeFailure, failure.suppressedExceptions.single())
        proxy.close()
        assertTrue(proxy.isClosed)
        assertNull(proxy.currentSignal())
        assertTrue(old.isClosed)
    }

    @Test
    fun `display never reads the source`() {
        val source = object : MutableSignal<Int> by createMutableSource(1) {
            override var value: Int
                get() = error("unexpected read")
                set(value) = error("unexpected write")
        }
        val proxy = createSignal(source)
        assertTrue(proxy.toString().contains("isBound=true"))
        proxy.close()
        assertTrue(proxy.toString().contains("isClosed=true"))
    }

    // ==================== takeOwnership tests ====================

    @Test
    fun `takeOwnership closes old signal on rebind`() {
        val source1 = createMutableSource(10)
        val source2 = createMutableSource(20)
        val signal = createSignal(source1, takeOwnership = true)

        assertFalse(source1.isClosed)

        bindTo(signal, source2)

        assertTrue(source1.isClosed)
        assertFalse(source2.isClosed)
    }

    @Test
    fun `takeOwnership closes source on close`() {
        val source = createMutableSource(10)
        val signal = createSignal(source, takeOwnership = true)

        signal.close()

        assertTrue(source.isClosed)
    }

    @Test
    fun `without takeOwnership source is not closed`() {
        val source = createMutableSource(10)
        val signal = createSignal(source, takeOwnership = false)

        signal.close()

        assertFalse(source.isClosed)
    }

    // ==================== isBound / currentSignal tests ====================

    @Test
    fun `isBound returns correct state`() {
        val signal = createUnboundSignal()
        assertFalse(signal.isBound())

        bindTo(signal, createMutableSource(10))
        assertTrue(signal.isBound())
    }

    @Test
    fun `currentSignal returns bound signal`() {
        val source = createMutableSource(10)
        val signal = createSignal(source)

        assertSame(source, signal.currentSignal())
    }

    @Test
    fun `currentSignal returns null when not bound`() {
        val signal = createUnboundSignal()
        assertNull(signal.currentSignal())
    }

    // ==================== Circular binding detection tests ====================

    @Test
    fun `wouldCreateCycle returns false for non-circular binding`() {
        val a = createSignal(createMutableSource(1))
        val b = createSignal(createMutableSource(2))

        assertFalse(wouldCreateCycle(a, b))
    }

    @Test
    fun `wouldCreateCycle returns true for direct self-binding`() {
        val a = createSignal(createMutableSource(1))

        assertTrue(wouldCreateCycle(a, a))
    }

    @Test
    fun `wouldCreateCycle returns true for simple cycle A to B to A`() {
        val a = createSignal(createMutableSource(1))
        val b = createUnboundSignal()

        bindTo(b, a)

        assertTrue(wouldCreateCycle(a, b))
    }

    @Test
    fun `wouldCreateCycle returns true for chain cycle A to B to C to A`() {
        val a = createSignal(createMutableSource(1))
        val b = createUnboundSignal()
        val c = createUnboundSignal()

        bindTo(b, a)
        bindTo(c, b)

        assertTrue(wouldCreateCycle(a, c))
    }

    @Test
    fun `wouldCreateCycle returns false for valid chain`() {
        val a = createSignal(createMutableSource(1))
        val b = createUnboundSignal()
        val c = createUnboundSignal()

        bindTo(b, a)

        assertFalse(wouldCreateCycle(c, a))
    }

    @Test
    fun `wouldCreateCycle returns false when target is regular Signal`() {
        val a = createSignal(createMutableSource(1))
        val b = signalOf(2)

        assertFalse(wouldCreateCycle(a, b))
    }

    @Test
    fun `bindTo throws on direct self-binding`() {
        val a = createSignal(createMutableSource(1))

        assertFailsWith<IllegalStateException> { bindTo(a, a) }
    }

    @Test
    fun `bindTo throws on simple cycle`() {
        val a = createSignal(createMutableSource(1))
        val b = createUnboundSignal()

        bindTo(b, a)

        assertFailsWith<IllegalStateException> { bindTo(a, b) }
    }

    @Test
    fun `bindTo throws on chain cycle`() {
        val a = createSignal(createMutableSource(1))
        val b = createUnboundSignal()
        val c = createUnboundSignal()

        bindTo(b, a)
        bindTo(c, b)

        assertFailsWith<IllegalStateException> { bindTo(a, c) }
    }

    @Test
    fun `bindTo allows valid rebinding without cycle`() {
        val a = createSignal(createMutableSource(1))
        val b = createSignal(createMutableSource(2))
        val c = createSignal(createMutableSource(3))

        bindTo(a, b)
        bindTo(a, c)

        assertEquals(3, a.value)
    }

    // ==================== Multiple successive rebindings ====================

    @Test
    fun `multiple successive rebindings work correctly`() {
        val signals = (1..5).map { createMutableSource(it * 10) }
        val bindable = createSignal(signals[0])
        val values = mutableListOf<Int>()

        bindable.subscribe { it.onSuccess { v -> values.add(v) } }

        for (i in 1 until signals.size) {
            values.clear()
            bindTo(bindable, signals[i])
            assertEquals((i + 1) * 10, bindable.value)
            assertTrue(values.contains((i + 1) * 10))
        }

        values.clear()
        signals[0].value = 999
        signals[1].value = 888
        signals[2].value = 777
        signals[3].value = 666
        signals[4].value = 555

        assertEquals(listOf(555), values)
        assertEquals(555, bindable.value)
    }

    @Test
    fun `rebinding to same signal is idempotent`() {
        val source = createMutableSource(10)
        val bindable = createSignal(source)
        val values = mutableListOf<Int>()

        bindable.subscribe { it.onSuccess { v -> values.add(v) } }
        values.clear()

        bindTo(bindable, source)
        bindTo(bindable, source)
        bindTo(bindable, source)

        source.value = 20
        assertEquals(20, bindable.value)
        assertTrue(values.contains(20))
    }

    @Test
    fun `rapid rebinding does not lose updates`() {
        val signals = (1..10).map { createMutableSource(it) }
        val bindable = createSignal(signals[0])
        val values = mutableListOf<Int>()

        bindable.subscribe { it.onSuccess { v -> values.add(v) } }

        signals.forEach { bindTo(bindable, it) }

        assertEquals(10, bindable.value)

        values.clear()
        signals.last().value = 100
        assertEquals(listOf(100), values)
    }

    @Test
    fun `rebinding clears dirty flag correctly`() {
        val source1 = createMutableSource(10)
        val source2 = createMutableSource(20)
        val bindable = createSignal(source1)

        assertEquals(10, bindable.value)

        source1.value = 15

        bindTo(bindable, source2)

        assertEquals(20, bindable.value)
    }
}
