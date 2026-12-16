package io.github.fenrur.signal.impl

import io.github.fenrur.signal.SubscribeListener
import io.github.fenrur.signal.UnSubscriber
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicReference

/**
 * Register before sampling the initial state. Each listener owns its delivery
 * cursor so a new subscription cannot acknowledge another listener's update.
 */
internal class ListenerList<T> {
    val closeListeners = CloseListeners()
    private val entries = CopyOnWriteArrayList<Entry<T>>()
    val isEmpty: Boolean get() = entries.isEmpty()

    fun subscribe(listener: SubscribeListener<T>, initial: () -> Snapshot<T>?): UnSubscriber {
        val entry = Entry(listener)
        entries.add(entry)
        try {
            entry.start(initial())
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

    private class Entry<T>(val listener: SubscribeListener<T>) {
        // The initial callback owns delivery until it returns, including during
        // a reentrant write. Producers never wait for user code to complete.
        private val active = AtomicBoolean(true)
        private val delivering = AtomicBoolean(true)
        private val pending = AtomicReference<Snapshot<T>?>(null)
        private var delivered: Snapshot<T>? = null

        fun cancel() {
            active.store(false)
            pending.store(null)
        }

        fun start(initial: Snapshot<T>?) {
            if (initial != null && active.load()) {
                delivered = initial
                listener(initial.result)
            }
            delivering.store(false)
            drain()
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
                            delivered = next
                            if (last != null && last.result == next.result) continue
                            // Subsequent failures are isolated from the other listeners.
                            runCatching { listener(next.result) }
                        }
                    }
                } finally {
                    delivering.store(false)
                }
            }
        }
    }
}
