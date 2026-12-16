package io.github.fenrur.signal

/**
 * A writable proxy that forwards reads and writes to its current [MutableSignal].
 * Use [BindingView] to inspect the binding without permission to change it.
 *
 * @param T the exact value type of every writable source
 */
interface BindableMutableSignal<T> : BindingView<T>, MutableSignal<T> {
    /**
     * Switches to [newSignal] and notifies observers of the new result.
     * If validation or the required subscription fails, the previous binding
     * is preserved and ownership of [newSignal] stays with the caller.
     *
     * With ownership enabled, a successful switch closes the previous source.
     * Cleanup errors are reported after the new binding has taken effect.
     */
    fun bindTo(newSignal: MutableSignal<T>)

    override fun currentSignal(): MutableSignal<T>?

    companion object {
        /** Whether binding [source] to [target] would create a circular dependency. */
        fun <T> wouldCreateCycle(source: BindableMutableSignal<T>, target: MutableSignal<T>): Boolean =
            BindableSignal.wouldCreateCycle(source, target)
    }
}
