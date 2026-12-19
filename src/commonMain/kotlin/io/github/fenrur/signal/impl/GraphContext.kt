package io.github.fenrur.signal.impl

/** Synchronous work local to a single call stack. No user state survives a flush. */
internal expect val graphContext: GraphContext

internal class GraphContext {
    var delegation: Delegation? = null
    private var delivering = false
    private var capturing = false
    private val steps = ArrayDeque<EffectNode>()

    fun execute(effect: EffectNode) {
        delivering = true
        try {
            effect.execute()
        } finally {
            delivering = false
            // An overlapping batch can still be open. Return any unfinished
            // work to the shared queue with its pending flag already set.
            while (steps.isNotEmpty()) SignalGraph.enqueuePending(steps.removeFirst())
        }
    }

    fun stage(effect: EffectNode): Boolean {
        if (!delivering || (!capturing && !SignalGraph.isInBatch())) return false
        if (effect.markPending()) steps.addLast(effect)
        return true
    }

    // A listener can perform several separate writes in the same queue turn.
    // Resolve triggers and freeze each observed step at the outer batch boundary.
    // Actual callbacks stay on the main queue, so delivery never recurses.
    fun finishBatch() {
        if (capturing || steps.isEmpty()) return
        capturing = true
        try {
            while (steps.isNotEmpty() && !SignalGraph.isInBatch()) steps.removeFirst().execute()
        } finally {
            capturing = false
        }
    }
}
