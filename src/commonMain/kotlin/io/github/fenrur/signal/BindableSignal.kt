package io.github.fenrur.signal

import io.github.fenrur.signal.impl.dependsOn

/**
 * A read-only proxy whose source can be replaced at runtime.
 * Use [BindingView] to inspect the binding without permission to change it.
 *
 * @param T the value type accepted by [bindTo]
 */
interface BindableSignal<T> : BindingView<T> {
    /**
     * Switches to [newSignal] and notifies observers of the new result.
     * If validation or the required subscription fails, the previous binding
     * is preserved and ownership of [newSignal] stays with the caller.
     *
     * With ownership enabled, a successful switch closes the previous source.
     * Cleanup errors are reported after the new binding has taken effect.
     */
    fun bindTo(newSignal: Signal<T>)

    companion object {
        /** Whether binding [source] to [target] would create a circular dependency. */
        fun <T> wouldCreateCycle(source: BindingView<T>, target: Signal<T>): Boolean =
            dependsOn(target, source)
    }
}
