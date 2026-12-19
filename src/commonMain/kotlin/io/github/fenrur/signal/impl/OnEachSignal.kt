package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/** The identity transform is pure. Its side effect belongs to the committed revision. */
internal class OnEachSignal<T>(
    private val source: Signal<T>,
    private val action: (T) -> Unit
) : AbstractComputedSignal<T>() {
    internal override val retainsHistory: Boolean get() = true
    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(source)

    init { initialize() }

    override fun Calculation<T>.computeValue(): T = read(source)
    override fun afterPublish(value: T) = action(value)
}
