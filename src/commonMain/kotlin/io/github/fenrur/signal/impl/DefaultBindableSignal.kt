package io.github.fenrur.signal.impl

import io.github.fenrur.signal.BindableSignal
import io.github.fenrur.signal.Signal

/** A read-only proxy whose source can be replaced at runtime. */
open class DefaultBindableSignal<T>(
    initial: Signal<T>? = null,
    takeOwnership: Boolean = false
) : AbstractBindingSignal<T, Signal<T>>(initial, takeOwnership), BindableSignal<T> {
    override fun bindTo(newSignal: Signal<T>) = replaceSource(newSignal)

    override fun toString(): String =
        "DefaultBindableSignal(isBound=${isBound()}, isClosed=$isClosed)"
}
