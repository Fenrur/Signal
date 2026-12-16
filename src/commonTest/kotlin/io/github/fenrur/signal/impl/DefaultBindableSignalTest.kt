package io.github.fenrur.signal.impl

import io.github.fenrur.signal.AbstractBindableSignalTest
import io.github.fenrur.signal.AbstractSignalTest
import io.github.fenrur.signal.BindableSignal
import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.mutableSignalOf
import io.github.fenrur.signal.signalOf
import kotlin.test.*

class DefaultBindableSignalTest : AbstractSignalTest<Signal<Int>>() {

    override fun createSignal(initial: Int): Signal<Int> {
        val source = signalOf(initial)
        return DefaultBindableSignal(source)
    }

    // ==================== Bindable-specific test implementation ====================

    class BindableBehaviorTests : AbstractBindableSignalTest<BindableSignal<Int>>() {

        override fun createUnboundSignal(): BindableSignal<Int> =
            DefaultBindableSignal()

        override fun createSignal(source: Signal<Int>): BindableSignal<Int> =
            DefaultBindableSignal(source)

        override fun createSignal(source: Signal<Int>, takeOwnership: Boolean): BindableSignal<Int> =
            DefaultBindableSignal(source, takeOwnership)

        override fun bindTo(signal: BindableSignal<Int>, source: Signal<Int>) {
            signal.bindTo(source)
        }

        override fun wouldCreateCycle(signal: BindableSignal<Int>, target: Signal<Int>): Boolean =
            BindableSignal.wouldCreateCycle(signal, target)
    }

    // ==================== DefaultBindableSignal-specific tests ====================

    @Test
    fun `can bind to read-only signal`() {
        val readOnly = signalOf(42)
        val signal = DefaultBindableSignal(readOnly)

        assertEquals(42, signal.value)
    }

    @Test
    fun `bindable signal reflects source value without write capability`() {
        val source = mutableSignalOf(10)
        val signal = DefaultBindableSignal(source)

        assertEquals(10, signal.value)

        source.value = 20
        assertEquals(20, signal.value)
    }

    @Test
    fun `read only binding accepts a narrower source`() {
        val proxy: BindableSignal<Any> = DefaultBindableSignal()
        proxy.bindTo(signalOf("initial"))
        assertEquals("initial", proxy.value)
        proxy.bindTo(mutableSignalOf(2))
        assertEquals(2, proxy.value)
    }

    @Test
    fun `toString shows binding state only`() {
        val proxy = DefaultBindableSignal<Int>()
        assertEquals("DefaultBindableSignal(isBound=false, isClosed=false)", proxy.toString())
        proxy.bindTo(signalOf(42))
        assertEquals("DefaultBindableSignal(isBound=true, isClosed=false)", proxy.toString())
    }
}
