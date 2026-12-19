package io.github.fenrur.signal.impl

import kotlin.concurrent.atomics.*

actual class CopyOnWriteArrayList<E> actual constructor() : AbstractMutableList<E>() {
    private val ref = AtomicReference<List<E>>(emptyList())

    actual override val size: Int get() = ref.load().size

    actual override fun get(index: Int): E = ref.load()[index]

    // A competing edit invalidates both the copy and the return value.
    // Retry the entire operation on a fresh snapshot.
    private inline fun <R> edit(
        beforeCopy: (List<E>) -> Unit = {},
        change: (ArrayList<E>) -> R
    ): R {
        while (true) {
            val current = ref.load()
            beforeCopy(current)
            val next = ArrayList(current)
            val result = change(next)
            if (ref.compareAndSet(current, next)) return result
        }
    }

    actual override fun add(index: Int, element: E) = edit { it.add(index, element) }

    actual override fun removeAt(index: Int): E = edit { it.removeAt(index) }

    actual override fun set(index: Int, element: E): E = edit { it.set(index, element) }

    actual override fun add(element: E): Boolean = edit { it.add(element) }

    actual override fun remove(element: E): Boolean {
        return edit(beforeCopy = { if (element !in it) return false }) { it.remove(element) }
    }

    actual override fun clear() {
        ref.store(emptyList())
    }

    actual override fun isEmpty(): Boolean = ref.load().isEmpty()

    actual override fun iterator(): MutableIterator<E> {
        // Return a snapshot iterator (like java CopyOnWriteArrayList)
        val snapshot = ref.load()
        return object : MutableIterator<E> {
            private val inner = snapshot.iterator()
            override fun hasNext(): Boolean = inner.hasNext()
            override fun next(): E = inner.next()
            override fun remove() {
                throw UnsupportedOperationException("CopyOnWriteArrayList iterator does not support remove")
            }
        }
    }
}
