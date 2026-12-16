package io.github.fenrur.signal.impl

import io.github.fenrur.signal.BindableSignal
import io.github.fenrur.signal.Signal

/** Walk both proxy edges and computed dependencies. Shared diamond nodes are legal. */
internal fun dependsOn(root: Signal<*>, target: Signal<*>): Boolean {
    val visited = mutableSetOf<SignalKey>()
    val pending = ArrayDeque<Signal<*>>()
    pending.addLast(root)
    while (pending.isNotEmpty()) {
        val node = pending.removeLast()
        if (node === target) return true
        if (!visited.add(SignalKey(node))) continue
        when (node) {
            is BindableSignal<*> -> node.currentSignal()?.let { pending.addLast(it) }
            is AbstractComputedSignal<*> -> pending.addAll(node.dependencies)
        }
    }
    return false
}
