package io.github.fenrur.signal.impl

import io.github.fenrur.signal.BindableMutableSignal
import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal

/** Writes are forwarded to the source captured at the start of the operation. */
class DefaultBindableMutableSignal<T>(
    initial: MutableSignal<T>? = null,
    takeOwnership: Boolean = false
) : DefaultBindableSignal<T>(initial, takeOwnership), BindableMutableSignal<T> {
    override fun bindTo(newSignal: Signal<T>) = super<BindableMutableSignal>.bindTo(newSignal)
    override fun bindTo(newSignal: MutableSignal<T>) = super<DefaultBindableSignal>.bindTo(newSignal)
    override fun currentSignal(): MutableSignal<T>? =
        super<DefaultBindableSignal>.currentSignal() as MutableSignal<T>?

    private fun writable(): MutableSignal<T> {
        val signal = checkNotNull(currentSignal()) { "BindableMutableSignal is not bound" }
        check(!signal.isClosed) { "Bound signal has been closed" }
        return signal
    }

    override var value: T
        get() = super<DefaultBindableSignal>.value
        set(newValue) {
            if (!isClosed) writable().value = newValue
        }

    override fun update(transform: (T) -> T) {
        if (!isClosed) writable().update(transform)
    }

    override fun toString(): String {
        val current = if (isBound()) value.toString() else "<not bound>"
        return "DefaultBindableMutableSignal(value=$current, isClosed=$isClosed, isBound=${isBound()})"
    }
}
