package io.github.fenrur.signal.impl

import io.github.fenrur.signal.BindableMutableSignal
import io.github.fenrur.signal.MutableSignal

/** Writes are forwarded to the source captured at the start of the operation. */
class DefaultBindableMutableSignal<T>(
    initial: MutableSignal<T>? = null,
    takeOwnership: Boolean = false
) : AbstractBindingSignal<T, MutableSignal<T>>(initial, takeOwnership), BindableMutableSignal<T> {
    init {
        check(initial?.isClosed != true) { "Cannot bind to a closed mutable signal" }
    }

    override fun bindTo(newSignal: MutableSignal<T>) = replaceSource(newSignal)

    private fun writable(): MutableSignal<T>? {
        var proxy = this
        while (true) {
            val signal = proxy.currentSignal()
            if (proxy.isClosed) return null
            checkNotNull(signal) { "BindableMutableSignal is not bound" }
            check(!signal.isClosed) { "Bound signal has been closed" }
            if (signal !is DefaultBindableMutableSignal<T>) return signal
            proxy = signal
        }
    }

    override var value: T
        get() = super.value
        set(newValue) {
            writable()?.value = newValue
        }

    override fun update(transform: (T) -> T) {
        writable()?.update(transform)
    }

    override fun toString(): String =
        "DefaultBindableMutableSignal(isBound=${isBound()}, isClosed=$isClosed)"
}
