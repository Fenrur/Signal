package io.github.fenrur.signal

import io.github.fenrur.signal.impl.DefaultMutableSignal
import kotlin.test.*

/**
 * Abstract threading tests for BindableSignal implementations.
 * Runs on JVM + Native (multi-threaded platforms).
 */
abstract class AbstractBindableSignalThreadingTest<S : Signal<Int>> {

    protected abstract fun createUnboundSignal(): S

    protected abstract fun createSignal(source: Signal<Int>): S

    protected fun createMutableSource(initial: Int): DefaultMutableSignal<Int> =
        DefaultMutableSignal(initial)

    protected abstract fun bindTo(signal: S, source: Signal<Int>)

    @Test
    fun `concurrent rebinding is thread-safe`() {
        val signals = (1..10).map { createMutableSource(it * 10) }
        val bindable = createSignal(signals[0])
        bindable.subscribe { }

        // Five workers replace the binding while another updates every source.
        runConcurrently(6, timeoutMs = 5_000) { worker ->
            if (worker < 5) {
                repeat(20) { i ->
                    bindTo(bindable, signals[(worker + i) % signals.size])
                }
            } else {
                repeat(100) { i -> signals.forEach { it.value = i * 100 } }
            }
        }
        assertEquals(9_900, bindable.value)

        // Bindable is still functional
        val finalSignal = createMutableSource(999)
        bindTo(bindable, finalSignal)
        assertEquals(999, bindable.value)
    }
}
