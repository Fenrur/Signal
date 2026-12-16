package io.github.fenrur.signal.impl

import io.github.fenrur.signal.UnSubscriber
import kotlin.concurrent.atomics.AtomicReference

/** A null list is terminal. Registration and closure share one CAS boundary. */
internal class CloseListeners {
    private class Entry(val callback: () -> Unit)
    private val entries = AtomicReference<List<Entry>?>(emptyList())

    fun register(callback: () -> Unit): UnSubscriber {
        val entry = Entry(callback)
        while (true) {
            val old = entries.load()
            if (old == null) {
                runCatching(callback)
                return {}
            }
            if (entries.compareAndSet(old, old + entry)) break
        }
        return {
            while (true) {
                val old = entries.load() ?: break
                if (entry !in old || entries.compareAndSet(old, old - entry)) break
            }
        }
    }

    fun finish() {
        val listeners = entries.exchange(null) ?: return
        for (entry in listeners) runCatching(entry.callback)
    }
}
