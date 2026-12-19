package io.github.fenrur.signal.impl

import io.github.fenrur.signal.SubscribeListener
import io.github.fenrur.signal.UnSubscriber
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicReference

/**
 * A bridge that samples independently can advance its own cursor before
 * delivery. It needs every revision, including a return to the last value.
 */
internal interface RevisionListener<T> {
    fun onRevision(snapshot: Snapshot<T>)
}

/**
 * Register before sampling the initial state. Each listener owns its delivery
 * cursor so a new subscription cannot acknowledge another listener's update.
 */
internal class ListenerList<T>(private val onDeferredFailure: () -> Unit = {}) {
    val closeListeners = CloseListeners()
    private val entries = CopyOnWriteArrayList<Entry<T>>()
    val isEmpty: Boolean get() = entries.isEmpty()

    fun subscribe(listener: SubscribeListener<T>, initial: (Entry<T>) -> Snapshot<T>?): UnSubscriber {
        val entry = Entry(listener) { failed ->
            entries.remove(failed)
            onDeferredFailure()
        }
        entries.add(entry)
        try {
            entry.start(initial(entry))
        } catch (error: Throwable) {
            entry.cancel()
            entries.remove(entry)
            throw error
        }
        return {
            entry.cancel()
            entries.remove(entry)
        }
    }

    fun emit(snapshot: Snapshot<T>) {
        for (entry in entries) entry.offer(snapshot)
    }

    fun clear() {
        for (entry in entries) entry.cancel()
        entries.clear()
        closeListeners.finish()
    }

    internal class Entry<T>(
        val listener: SubscribeListener<T>,
        private val detach: (Entry<T>) -> Unit
    ) {
        // The initial callback owns delivery until it returns, including during
        // a reentrant write. Producers never wait for user code to complete.
        private val active = AtomicBoolean(true)
        private val delivering = AtomicBoolean(true)
        private val pending = AtomicReference<Snapshot<T>?>(null)
        private var delivered: Snapshot<T>? = null

        // The JVM bridge implements both interfaces with the same T.
        // On JS, a Kotlin class cannot implement a function interface.
        @Suppress("UNCHECKED_CAST")
        private val revisionListener = listener as? RevisionListener<T>

        fun isActive() = active.load()

        fun cancel() {
            active.store(false)
            pending.store(null)
        }

        fun start(initial: Snapshot<T>?) {
            if (initial != null && active.load()) {
                delivered = initial
                deliver(null, initial)
            }
            delivering.store(false)
            drain()
        }

        private fun deliver(last: Snapshot<T>?, next: Snapshot<T>) {
            // equals() is application code. It may cancel or close the view.
            if (revisionListener != null) {
                if (active.load()) revisionListener.onRevision(next)
            } else if ((last == null || !last.result.sameResult(next.result)) && active.load()) {
                listener(next.result)
            }
        }

        fun offer(value: Snapshot<T>) {
            if (!active.load()) return
            while (true) {
                val old = pending.load()
                if (old != null && old.version >= value.version) return
                if (pending.compareAndSet(old, value)) break
            }
            drain()
        }

        private fun drain() {
            while (pending.load() != null && delivering.compareAndSet(false, true)) {
                try {
                    while (true) {
                        val next = pending.exchange(null) ?: break
                        if (!active.load()) break
                        val last = delivered
                        if (last == null || next.version > last.version) {
                            try {
                                // The JVM bridge tracks its own first-request sample.
                                val current = if (last == null || revisionListener != null) next
                                    else next.observedAfter(last)
                                delivered = current
                                deliver(last, current)
                            } catch (_: Throwable) {
                                // A deferred first callback cannot throw back through
                                // subscribe(). Still detach it, even on reentrant writes.
                                if (last == null) {
                                    cancel()
                                    runCatching { detach(this) }
                                }
                            }
                        }
                    }
                } finally {
                    delivering.store(false)
                }
            }
        }
    }
}
