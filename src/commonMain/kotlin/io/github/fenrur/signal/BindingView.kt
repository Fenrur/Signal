package io.github.fenrur.signal

/**
 * Read-only access to the value and binding of a [BindableSignal] or [BindableMutableSignal].
 * This view can be widened without granting permission to replace the source.
 */
interface BindingView<out T> : Signal<T> {
    /** The currently bound signal, or null if unbound or closed. */
    fun currentSignal(): Signal<T>?

    /** Whether this proxy currently has a source. */
    fun isBound(): Boolean
}
