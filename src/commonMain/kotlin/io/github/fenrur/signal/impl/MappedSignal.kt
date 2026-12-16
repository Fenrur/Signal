package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/**
 * A [io.github.fenrur.signal.Signal] that transforms values using a mapping function, with glitch-free semantics.
 *
 * @param S the type of source values
 * @param R the type of transformed values
 * @param source the source signal
 * @param transform the transformation function
 */
class MappedSignal<S, R>(
    private val source: Signal<S>,
    private val transform: (S) -> R
) : AbstractComputedSignal<R>() {

    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(source)

    // Appending a map to a freshly built chain need not revisit every
    // prefix. This shortcut is valid only for a single versioned built-in
    // root. Dynamic inputs, StateFlow and external implementations still pull.
    private val root: DefaultMutableSignal<*>? = when (source) {
        is DefaultMutableSignal<*> -> source
        is MappedSignal<*, *> -> source.root
        else -> null
    }
    private val builtAt = root?.version

    init {
        ReadPass.capture {
            if (root != null && source is MappedSignal<*, *> && read(root).version == source.builtAt) {
                reuseInitializedMap(source)
            }
            read(this@MappedSignal)
        }.result.getOrThrow()
    }

    override fun Calculation<R>.computeValue(): R = transform(read(source))

    override fun toString(): String = "MappedSignal(isClosed=$isClosed)"
}
