package io.github.fenrur.signal.impl

import kotlin.concurrent.atomics.AtomicBoolean

/** At most one queued execution. Work triggered during run() can enqueue the next one. */
internal abstract class CoalescedEffect : EffectNode {
    private val pending = AtomicBoolean(false)

    final override fun markPending(): Boolean = pending.compareAndSet(false, true)

    final override fun execute() {
        pending.store(false)
        run()
    }

    protected abstract fun run()
}
