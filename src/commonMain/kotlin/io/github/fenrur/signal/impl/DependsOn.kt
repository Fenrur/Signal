package io.github.fenrur.signal.impl

import io.github.fenrur.signal.BindingView
import io.github.fenrur.signal.Signal

/** Walk both proxy edges and computed dependencies. Shared diamond nodes are legal. */
internal fun dependsOn(
    root: Signal<*>,
    target: Signal<*>,
    selectors: MutableList<Signal<*>>? = null,
    pass: ReadPass? = null
): Boolean {
    val visited = mutableSetOf<SignalKey>()
    val pending = ArrayDeque<Signal<*>>()
    pending.addLast(root)
    while (pending.isNotEmpty()) {
        val node = pending.removeLast()
        if (node === target) return true
        if (!visited.add(SignalKey(node))) continue
        if (node is AbstractBindingSignal<*, *> && selectors != null) {
            // Validate the revision seen before currentSignal(). A rebind
            // during traversal could otherwise precede the recovery edge.
            val changes = node.bindingChanges
            pass?.read(changes)
            selectors.add(changes)
        }
        when (node) {
            is FlattenSignal<*> -> {
                val selector = node.selector
                selectors?.add(selector)
                pending.addLast(selector)
                val inner = if (pass == null) runCatching { selector.value }.getOrNull()
                else pass.read(selector).result.getOrNull()
                if (inner is Signal<*>) pending.addLast(inner)
            }
            is BindingView<*> -> node.currentSignal()?.let { pending.addLast(it) }
            is AbstractComputedSignal<*> -> pending.addAll(node.dependencies)
        }
    }
    return false
}
