package io.github.fenrur.signal.impl

import io.github.fenrur.signal.BindableSignal
import io.github.fenrur.signal.Signal
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.AtomicReference

// A cycle check can span several proxies. Reserve a revision only for the
// final CAS, after traversal and all potentially user-defined code have run.
private val bindingRevision = AtomicLong(0L)

/** A switchable source. An absent binding record denotes terminal closure. */
open class DefaultBindableSignal<T>(
    initial: Signal<T>? = null,
    private val takeOwnership: Boolean = false
) : AbstractComputedSignal<T>(), BindableSignal<T> {
    private class Binding<T>(val signal: Signal<T>?)
    private val binding = AtomicReference<Binding<T>?>(Binding(initial))

    override val sources: List<Signal<*>> get() = listOfNotNull(binding.load()?.signal)
    override fun currentSignal(): Signal<T>? = binding.load()?.signal
    override fun isBound(): Boolean = currentSignal() != null

    override fun Calculation<T>.computeValue(): T {
        check(inputCount == 1) { "BindableSignal is not bound" }
        return readAt(0)
    }

    override fun bindTo(newSignal: Signal<T>) {
        if (isClosed || currentSignal() === newSignal) return
        check(!dependsOn(newSignal, this)) { "Circular binding detected: binding would create a cycle" }
        // Validate the incoming value before relinquishing the previous binding.
        newSignal.value
        while (true) {
            val old = binding.load() ?: return
            if (old.signal === newSignal) return
            val revision = bindingRevision.load()
            if (revision % 2L != 0L) continue
            check(!dependsOn(newSignal, this)) { "Circular binding detected: binding would create a cycle" }
            if (!bindingRevision.compareAndSet(revision, revision + 1)) continue
            val installed = try {
                binding.compareAndSet(old, Binding(newSignal))
            } finally {
                bindingRevision.store(revision + 2)
            }
            if (!installed) continue
            batch {
                invalidateInputs()
                SignalGraph.incrementGlobalVersion()
                reconcile()
                markDirty()
                if (takeOwnership) old.signal?.close()
            }
            return
        }
    }

    override fun close() {
        val old = binding.exchange(null) ?: return
        super.close()
        invalidateInputs()
        SignalGraph.incrementGlobalVersion()
        if (takeOwnership) old.signal?.close()
    }

    override fun toString(): String {
        val current = if (isBound()) value.toString() else "<not bound>"
        return "DefaultBindableSignal(value=$current, isClosed=$isClosed, isBound=${isBound()})"
    }
}
