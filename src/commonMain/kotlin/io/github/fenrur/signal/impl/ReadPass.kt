package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/** One memo table per top-level read, shared by every branch of a diamond. */
internal class ReadPass {
    private val seen = mutableMapOf<SignalKey, Snapshot<*>?>()
    private var epoch = SignalGraph.globalVersion.load()

    private class Frame(val signal: AbstractComputedSignal<*>, val key: SignalKey) {
        val evaluation = signal.Evaluation()
        var sources: List<Signal<*>>? = null
        val inputs = mutableListOf<AbstractComputedSignal.Input>()
    }

    fun reuseInitializedMap(source: MappedSignal<*, *>) {
        seen[SignalKey(source)] = source.cachedOutput()
    }

    // Depth-first postorder with explicit frames. Entries are absent before
    // traversal, null on the active path and immutable snapshots afterwards.
    @Suppress("UNCHECKED_CAST")
    fun <T> read(signal: Signal<T>): Snapshot<T> {
        val stack = ArrayDeque<Frame>()
        fun visit(node: Signal<*>) {
            val key = SignalKey(node)
            if (seen[key] != null) return
            check(!seen.containsKey(key)) { "Circular signal dependency" }
            if (node is AbstractComputedSignal<*>) {
                seen[key] = null
                stack.addLast(Frame(node, key))
            } else seen[key] = leaf(node)
        }

        visit(signal)
        while (stack.isNotEmpty()) {
            val frame = stack.last()
            if (frame.sources == null) {
                val selector = frame.signal.selector
                if (selector != null && seen[SignalKey(selector)] == null) {
                    visit(selector)
                    continue
                }
                frame.sources = frame.signal.inputs(this)
            }
            val sources = checkNotNull(frame.sources)
            if (frame.inputs.size < sources.size) {
                val input = sources[frame.inputs.size]
                val snapshot = seen[SignalKey(input)]
                if (snapshot == null) visit(input)
                else frame.inputs.add(AbstractComputedSignal.Input(input, snapshot))
            } else {
                seen[frame.key] = frame.evaluation.finish(this, frame.inputs)
                stack.removeLast()
            }
        }
        return seen[SignalKey(signal)] as Snapshot<T>
    }

    private fun <T> leaf(signal: Signal<T>): Snapshot<T> =
        when (signal) {
            is DefaultMutableSignal<T> -> signal.snapshot()
            is StateFlowSignal<T> -> signal.snapshot()
            is MutableStateFlowSignal<T> -> signal.snapshot()
            is SourceSignalNode -> {
                val revision = signal.version
                val result = runCatching { signal.value }
                if (revision != signal.version) throw Retry()
                Snapshot(revision, result)
            }
            is ComputedSignalNode -> {
                val revision = signal.version
                val result = runCatching { signal.value }
                if (revision != signal.version) throw Retry()
                Snapshot(revision, result)
            }
            else -> Snapshot(0, runCatching { signal.value })
        }

    // Only check the leaves we actually read. An unrelated write (for example
    // a logging counter inside a transform) must not force another evaluation.
    fun checkStable() {
        val current = SignalGraph.globalVersion.load()
        if (current == epoch) return
        for ((key, snapshot) in seen) {
            if (snapshot == null) continue
            val version = when (val signal = key.signal) {
                is SourceSignalNode -> signal.version
                is ComputedSignalNode -> signal.version
                else -> continue
            }
            if (version != snapshot.version) throw Retry()
        }
        epoch = current
    }

    class Retry : Exception()

    companion object {
        fun <T> sample(signal: Signal<T>): Snapshot<T> = capture { read(signal) }

        inline fun <T> capture(block: ReadPass.() -> T): T {
            while (true) {
                val pass = ReadPass()
                try {
                    val result = pass.block()
                    pass.checkStable()
                    return result
                } catch (_: Retry) {
                    // A newer revision won publication. Drop all captured inputs together.
                }
            }
        }
    }
}
