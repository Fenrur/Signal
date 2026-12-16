package io.github.fenrur.signal.impl

import io.github.fenrur.signal.AbstractBindableSignalTest
import io.github.fenrur.signal.AbstractMutableSignalTest
import io.github.fenrur.signal.BindableMutableSignal
import io.github.fenrur.signal.BindableSignal
import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.test.*

class DefaultBindableMutableSignalTest : AbstractMutableSignalTest() {

    override fun createSignal(initial: Int): MutableSignal<Int> {
        val source = DefaultMutableSignal(initial)
        return DefaultBindableMutableSignal(source)
    }

    override fun createNullableSignal(): MutableSignal<Int?> {
        val source = DefaultMutableSignal<Int?>(null)
        return DefaultBindableMutableSignal(source)
    }

    // ==================== Bindable-specific test implementation ====================

    class BindableBehaviorTests : AbstractBindableSignalTest<BindableMutableSignal<Int>>() {

        override fun createUnboundSignal(): BindableMutableSignal<Int> =
            DefaultBindableMutableSignal()

        override fun createSignal(source: Signal<Int>): BindableMutableSignal<Int> {
            val mutableSource = source as? MutableSignal<Int>
                ?: DefaultMutableSignal(source.value)
            return DefaultBindableMutableSignal(mutableSource)
        }

        override fun createSignal(source: Signal<Int>, takeOwnership: Boolean): BindableMutableSignal<Int> {
            val mutableSource = source as? MutableSignal<Int>
                ?: DefaultMutableSignal(source.value)
            return DefaultBindableMutableSignal(
                mutableSource,
                takeOwnership
            )
        }

        override fun bindTo(signal: BindableMutableSignal<Int>, source: Signal<Int>) {
            val mutableSource = source as? MutableSignal<Int>
                ?: DefaultMutableSignal(source.value)
            signal.bindTo(mutableSource)
        }

        override fun wouldCreateCycle(signal: BindableMutableSignal<Int>, target: Signal<Int>): Boolean =
            BindableSignal.wouldCreateCycle(signal, target)
    }

    // ==================== DefaultBindableMutableSignal-specific tests ====================

    @Test
    fun `binding a matching writable source preserves its type`() {
        val proxy: BindableMutableSignal<Any> = DefaultBindableMutableSignal()
        val source = DefaultMutableSignal<Any>("initial")
        proxy.bindTo(source)
        val current: MutableSignal<Any>? = proxy.currentSignal()
        assertSame(source, current)
        proxy.value = 42
        assertEquals(42, source.value)
        assertEquals("DefaultBindableMutableSignal(isBound=true, isClosed=false)", proxy.toString())
    }

    @Test
    fun `setting value updates the bound source`() {
        val source = DefaultMutableSignal(10)
        val signal = DefaultBindableMutableSignal(source)

        signal.value = 20

        assertEquals(20, source.value)
    }

    @Test
    fun `update updates the bound source`() {
        val source = DefaultMutableSignal(10)
        val signal = DefaultBindableMutableSignal(source)

        signal.update { it + 5 }

        assertEquals(15, source.value)
    }
}
