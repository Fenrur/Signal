package io.github.fenrur.signal.impl

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal

/** A writable mapping. Readers share the same validation and recovery path as map. */
class BimappedSignal<S, R>(
    private val source: MutableSignal<S>,
    private val forward: (S) -> R,
    private val reverse: (R) -> S
) : AbstractComputedSignal<R>(), MutableSignal<R> {
    internal override val standardEdges: Boolean get() = true
    override val sources: List<Signal<*>> = listOf(source)

    override fun Calculation<R>.computeValue(): R = forward(read(source))

    override var value: R
        get() = super.value
        set(new) = write { source.value = reverse(new) }

    override fun update(transform: (R) -> R) = write {
        source.update { original ->
            val current = forward(original)
            val next = transform(current)
            // A projection may discard information, e.g. "001" becomes 1.
            if (next == current) original else reverse(next)
        }
    }

    private inline fun write(crossinline block: () -> Unit) {
        if (isClosed) return
        batch {
            try {
                block()
                recoverWrite()
            } catch (error: Throwable) {
                reportError(error)
                throw error
            }
        }
    }

    override fun toString(): String = "BimappedSignal(isClosed=$isClosed)"
}
