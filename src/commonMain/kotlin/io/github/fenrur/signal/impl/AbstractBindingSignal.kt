package io.github.fenrur.signal.impl

import io.github.fenrur.signal.BindingView
import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.UnSubscriber
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.AtomicReference

// Cycle checks can span multiple proxies. Reserve a revision only for the
// final CAS, after traversal and all potentially user-defined code have run.
private val bindingRevision = AtomicLong(0L)

/** Shared binding lifecycle, with the permitted source type fixed by each proxy. */
abstract class AbstractBindingSignal<T, S : Signal<T>> internal constructor(
    initial: S?,
    private val takeOwnership: Boolean
) : AbstractComputedSignal<T>(), BindingView<T> {
    // Demand is part of the record even while unbound. A concurrent change
    // of demand forces the switch to retry with the right subscription.
    private inner class Binding(val signal: S?, val observed: Boolean) {
        val disconnect: UnSubscriber? = if (observed && signal != null) {
            connect(signal) { binding.load() === this }
        } else null
    }

    // A null record denotes terminal closure. Each prepared connection is
    // active only while its own record is installed.
    private val binding: AtomicReference<Binding?> = AtomicReference(Binding(initial, false))

    override val sources: List<Signal<*>> get() = listOfNotNull(binding.load()?.signal)
    override val isClosed: Boolean get() = binding.load() == null
    override fun currentSignal(): S? = binding.load()?.signal
    override fun isBound(): Boolean = currentSignal() != null

    override fun Calculation<T>.computeValue(): T {
        check(inputCount == 1) { "BindableSignal is not bound" }
        return readAt(0)
    }

    override fun reconcile() {
        while (true) {
            val old = binding.load() ?: return
            val observed = hasDemand
            if (old.observed == observed) return
            val next = Binding(old.signal, observed)
            if (binding.compareAndSet(old, next)) old.disconnect?.invoke() else next.disconnect?.invoke()
        }
    }

    protected fun replaceSource(newSignal: S) {
        if (isClosed || currentSignal() === newSignal) return
        checkAcyclic(newSignal)
        newSignal.value
        while (true) {
            val old = binding.load() ?: return
            if (old.signal === newSignal) return
            // A rejected subscription leaves both the previous edge and its
            // ownership intact. No user code runs under the revision guard.
            val next = Binding(newSignal, old.observed)
            if (!install(old, next)) continue
            batch {
                invalidateInputs()
                SignalGraph.incrementGlobalVersion()
                retire(old) { markDirty() }
            }
            return
        }
    }

    private fun checkAcyclic(signal: S) {
        check(!dependsOn(signal, this)) { "Circular binding detected: binding would create a cycle" }
    }

    private fun install(old: Binding, next: Binding): Boolean {
        var failure: Throwable? = null
        try {
            while (binding.load() === old) {
                val revision = bindingRevision.load()
                if (revision % 2L != 0L) continue
                checkAcyclic(checkNotNull(next.signal))
                if (!bindingRevision.compareAndSet(revision, revision + 1)) continue
                try {
                    if (binding.compareAndSet(old, next)) return true
                } finally {
                    bindingRevision.store(revision + 2)
                }
            }
        } catch (error: Throwable) {
            failure = error
        }
        disposeAll(listOfNotNull(next.disconnect), failure)
        return false
    }

    private fun retire(old: Binding, notify: () -> Unit) {
        val close = if (takeOwnership) old.signal?.let { it::close } else null
        disposeAll(listOfNotNull(notify, old.disconnect, close))
    }

    override fun close() {
        val old = binding.exchange(null) ?: return
        invalidateInputs()
        SignalGraph.incrementGlobalVersion()
        retire(old) { super.close() }
    }
}
