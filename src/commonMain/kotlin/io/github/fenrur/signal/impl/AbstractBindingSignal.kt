package io.github.fenrur.signal.impl

import io.github.fenrur.signal.BindingView
import io.github.fenrur.signal.BindableMutableSignal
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
        // Written only before the binding CAS publishes this generation.
        var edge: Removal? = null
        val disconnect: UnSubscriber? get() = edge?.let { it::dispose }
        fun isCurrent() = binding.load() === this
    }

    // Access only under the revision guard. A pending retirement belongs to
    // the displaced generation, even if the same source is installed again.
    private val pending = mutableListOf<Binding>()
    private val closing = mutableListOf<Binding>()

    // A null record denotes terminal closure. Each prepared connection is
    // active only while its own record is installed.
    private val binding: AtomicReference<Binding?> = AtomicReference(Binding(initial, false))

    // A rejected cyclic path may observe a rebind without reading or
    // connecting the current (cyclic) value.
    private val changes = lazy { DefaultMutableSignal(0L) }
    internal val bindingChanges get() = changes.value

    override val sources: List<Signal<*>> get() = listOfNotNull(binding.load()?.signal)
    override val isClosed: Boolean get() = binding.load() == null
    override fun currentSignal(): S? = binding.load()?.signal
    override fun isBound(): Boolean = currentSignal() != null

    override fun Calculation<T>.computeValue(): T {
        check(inputCount == 1) { "BindableSignal is not bound" }
        return readAt(0)
    }

    internal override val standardEdges: Boolean
        get() = this is DefaultBindableMutableSignal<*> || this::class == DefaultBindableSignal::class

    override fun reconcile() = super.reconcile()

    internal override fun connectionPlan(): ConnectionPlan? {
        val old = binding.load() ?: return null
        val observed = hasDemand
        if (old.observed == observed) return null
        val next = Binding(old.signal, observed)
        val wanted = if (observed) listOfNotNull(next.signal) else emptyList()
        return ConnectionPlan(wanted, next::isCurrent) { prepared ->
            next.edge = prepared.singleOrNull()
            if (binding.compareAndSet(old, next)) listOfNotNull(old.edge) else prepared
        }
    }

    protected fun replaceSource(newSignal: S) {
        if (isClosed || currentSignal() === newSignal) return
        validate(newSignal)
        newSignal.value
        while (true) {
            val old = binding.load() ?: return
            if (old.signal === newSignal) return
            // A rejected subscription leaves both the previous edge and its
            // ownership intact. No user code runs under the revision guard.
            val next = Binding(newSignal, old.observed)
            if (old.observed) next.edge = connect(newSignal, next::isCurrent)
            if (!install(old, next)) continue
            batch {
                invalidateInputs()
                SignalGraph.incrementGlobalVersion()
                retire(old) {
                    if (changes.isInitialized()) bindingChanges.update { it + 1 }
                    markDirty()
                }
            }
            return
        }
    }

    private fun validate(signal: S) {
        if (this is BindableMutableSignal<*>) {
            check(!signal.isClosed) { "Cannot bind to a closed mutable signal" }
        }
        check(!dependsOn(signal, this)) { "Circular binding detected: binding would create a cycle" }
    }

    private fun install(old: Binding, next: Binding): Boolean {
        var failure: Throwable? = null
        try {
            while (binding.load() === old) {
                val revision = bindingRevision.load()
                if (revision % 2L != 0L) continue
                validate(checkNotNull(next.signal))
                if (!bindingRevision.compareAndSet(revision, revision + 1)) continue
                try {
                    if (takeOwnership) {
                        check(closing.none { it.signal === next.signal }) { "Source is being closed" }
                    }
                    if (binding.compareAndSet(old, next)) {
                        if (takeOwnership) {
                            pending.removeAll { it.signal === next.signal }
                            if (old.signal != null) pending.add(old)
                        }
                        return true
                    }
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

    private inline fun <R> withRevision(block: () -> R): R {
        while (true) {
            val revision = bindingRevision.load()
            if (revision % 2L != 0L || !bindingRevision.compareAndSet(revision, revision + 1)) continue
            try {
                return block()
            } finally {
                bindingRevision.store(revision + 2)
            }
        }
    }

    private fun retire(old: Binding, notify: () -> Unit) {
        disposeAll(listOfNotNull(notify, old.disconnect, {
            // Detachment may have re-entered bindTo. Claim the close only if
            // this generation still owns it, and run user code outside the guard.
            if (takeOwnership && withRevision { pending.remove(old).also { if (it) closing.add(old) } }) {
                try {
                    old.signal?.close()
                } finally {
                    withRevision { closing.remove(old) }
                }
            }
        }))
    }

    private fun detach(onFailure: (Throwable) -> Unit): Signal<*>? {
        val old = binding.exchange(null) ?: return null
        invalidateInputs()
        SignalGraph.incrementGlobalVersion()
        try {
            val stopWatching = if (changes.isInitialized()) bindingChanges::close else null
            disposeAll(listOfNotNull({ super.close() }, stopWatching, old.disconnect))
        } catch (error: Throwable) {
            onFailure(error)
        }
        return if (takeOwnership) old.signal else null
    }

    override fun close() {
        // Detach each owner before closing its source. Continue after a failed
        // cleanup and preserve virtual close() at the first custom boundary.
        var node: AbstractBindingSignal<*, *> = this
        var failure: Throwable? = null
        while (true) {
            val owned = node.detach { error ->
                val first = failure
                if (first == null) failure = error else if (error !== first) first.addSuppressed(error)
            }
            if (owned is AbstractBindingSignal<*, *> && owned.standardEdges) {
                node = owned
            } else {
                disposeAll(listOfNotNull(owned?.let { it::close }), failure)
                return
            }
        }
    }
}
