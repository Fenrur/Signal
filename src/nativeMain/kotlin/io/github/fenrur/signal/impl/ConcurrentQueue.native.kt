package io.github.fenrur.signal.impl

import kotlin.concurrent.atomics.AtomicReference

/** Persistent two-stack FIFO. Popping the last node releases the entire queue. */
actual class ConcurrentQueue<E> actual constructor() {
    private class Node<E>(val item: E, val next: Node<E>?)
    private class State<E>(val front: Node<E>?, val back: Node<E>?)
    private val state = AtomicReference(State<E>(null, null))

    actual fun offer(element: E): Boolean {
        while (true) {
            val old = state.load()
            val next = State(old.front, Node(element, old.back))
            if (state.compareAndSet(old, next)) return true
        }
    }

    actual fun poll(): E? {
        while (true) {
            val old = state.load()
            var front = old.front
            var back = old.back
            if (front == null) {
                while (back != null) {
                    front = Node(back.item, front)
                    back = back.next
                }
            }
            val head = front ?: return null
            if (state.compareAndSet(old, State(head.next, back))) return head.item
        }
    }

    actual fun isNotEmpty(): Boolean = state.load().let { it.front != null || it.back != null }
}
