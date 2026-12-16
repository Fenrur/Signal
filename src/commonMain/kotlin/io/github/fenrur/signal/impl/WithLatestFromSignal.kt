package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/**
 * Only a change to [source] can trigger an emission. An explicit [value] read
 * samples both current values without advancing the notification cache.
 */
class WithLatestFromSignal<A, B, R>(
    private val source: Signal<A>,
    private val other: Signal<B>,
    private val combiner: (A, B) -> R
) : AbstractComputedSignal<R>() {

    override val sources: List<Signal<*>> = listOf(source)
    // A sampled input must participate in cycle detection even though it never triggers updates.
    internal override val dependencies: List<Signal<*>> = listOf(source, other)

    init {
        initialize()
    }

    override fun Calculation<R>.computeValue(): R = combiner(read(source), sample(other))

    override val value: R
        get() = ReadPass.capture {
            combiner(read(source).result.getOrThrow(), read(other).result.getOrThrow())
        }

    override val perListenerEquality: Boolean get() = true
    override fun initialValue(result: Result<R>): Result<R> = runCatching { value }

    override fun toString(): String = "WithLatestFromSignal(value=$value, isClosed=$isClosed)"
}
