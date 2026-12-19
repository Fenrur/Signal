package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.SubscribeListener
import io.github.fenrur.signal.UnSubscriber

/**
 * Kotlin delegation forwards value and subscribe, but hides graph interfaces.
 * Recognize synchronous forwarding without bypassing a user-defined getter
 * or subscribe override. Never retain the wrapper or its listener globally.
 */
internal class Delegation private constructor(
    private val listener: Function1<*, Unit>? = null,
    private val target: DirtyMarkable? = null
) {
    private var sample: Snapshot<*>? = null

    private inline fun <T> scoped(block: () -> T): T {
        val outer = graphContext.delegation
        graphContext.delegation = this
        return try {
            block()
        } finally {
            graphContext.delegation = outer
        }
    }

    companion object {
        fun <T> subscribe(signal: Signal<T>, target: DirtyMarkable, listener: SubscribeListener<T>): UnSubscriber =
            Delegation(listener, target).scoped { signal.subscribe(listener) }

        // Match only the original callback. A wrapper that transforms its
        // notifications keeps full control of its own subscribe contract.
        fun targetOf(listener: Function1<*, Unit>): DirtyMarkable? {
            val current = graphContext.delegation ?: return null
            return if (current.listener === listener) current.target else null
        }

        fun <T> read(signal: Signal<T>): Snapshot<T> {
            val scope = Delegation()
            val result = scope.scoped { runCatching { signal.value } }
            val forwarded = scope.sample
            // Preserve the actual public result, even for a transforming wrapper.
            if (forwarded != null && forwarded.result.sameResult(result)) {
                return Snapshot(forwarded.version, result, forwarded.trigger, forwarded.stateful)
            }
            return Snapshot(0, result)
        }

        fun <T> unwrap(snapshot: Snapshot<T>): T {
            graphContext.delegation?.sample = snapshot
            return snapshot.result.getOrThrow()
        }
    }
}
