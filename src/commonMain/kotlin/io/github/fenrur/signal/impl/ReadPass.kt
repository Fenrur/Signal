package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/** One memo table per top-level read, shared by every branch of a diamond. */
internal class ReadPass {
    private val seen = mutableMapOf<SignalKey, Snapshot<*>?>()
    private var epoch = SignalGraph.globalVersion.load()
    private var notifying = false

    // Only observation cursors opened during a batch need this side table.
    // Track which paths actually carry primary notifications to the observer.
    private var intermediate: MutableMap<SignalKey, Set<AbstractComputedSignal.Input>>? = null

    fun watchPrimary(sampler: WithLatestFromSignal<*, *, *>, previous: Snapshot<*>) {
        val watched = intermediate ?: return
        val current = read(sampler.selector)
        if (!previous.result.sameResult(current.result)) {
            watched[SignalKey(sampler)] = setOf(AbstractComputedSignal.Input(sampler.selector, current))
        }
    }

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
                val frame = Frame(node, key)
                val failure = if (notifying) frame.evaluation.pendingFailure() else null
                seen[key] = failure
                if (failure == null) stack.addLast(frame)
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
                try {
                    frame.sources = frame.signal.inputs(this)
                } catch (error: Throwable) {
                    if (!notifying || error is Retry) throw error
                    // Publish a rejected dynamic connection at its origin, so
                    // projections and triggers see the same failed revision.
                    seen[frame.key] = frame.evaluation.fail(this, error)
                    stack.removeLast()
                    continue
                }
            }
            val sources = checkNotNull(frame.sources)
            if (frame.inputs.size < sources.size) {
                val input = sources[frame.inputs.size]
                val snapshot = seen[SignalKey(input)]
                if (snapshot == null) visit(input)
                else frame.inputs.add(AbstractComputedSignal.Input(input, snapshot))
            } else {
                seen[frame.key] = frame.evaluation.finish(this, frame.inputs)
                val watched = intermediate
                if (!watched.isNullOrEmpty() && frame.signal !is WithLatestFromSignal<*, *, *>) {
                    // A nested sampler has its own primary. Never propagate
                    // a watch through its secondary or an equal projection.
                    val paths = frame.inputs.mapNotNull { watched[SignalKey(it.signal)] }
                    if (paths.isNotEmpty()) watched[frame.key] = paths.reduce { a, b -> a + b }
                }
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

        fun <T> notification(signal: Signal<T>): Snapshot<T> = sampleNotification(signal) { read(signal) }

        private fun <T> sampleNotification(signal: Signal<T>, sample: ReadPass.() -> Snapshot<T>): Snapshot<T> = try {
            capture {
                notifying = true
                sample()
            }
        } catch (error: Throwable) {
            if (signal is AbstractComputedSignal<T>) signal.storeFailure(error)
            else Snapshot(0, Result.failure(error))
        }

        // A primary round trip suppresses the shared notification. Only an
        // observer that actually sampled an intermediate primary needs a pull.
        fun <T> observe(signal: Signal<T>, active: () -> Boolean, offer: (Snapshot<T>) -> Unit): Snapshot<T> {
            if (!SignalGraph.isInBatch()) return sample(signal)
            val (initial, primaries) = capture {
                intermediate = mutableMapOf()
                read(signal) to intermediate?.get(SignalKey(signal))
            }
            if (primaries != null) SignalGraph.scheduleEffect(object : EffectNode {
                override fun markPending() = true
                override fun execute() {
                    if (!active()) return
                    val snapshot = sampleNotification(signal) {
                        // A delegated primary can suppress the entire round trip.
                        // Verify it changed relative to this particular cursor.
                        val changed = primaries.any { !read(it.signal).result.sameResult(it.snapshot.result) }
                        if (changed) read(signal) else initial
                    }
                    if (SignalGraph.isInBatch()) SignalGraph.scheduleEffect(this)
                    else if (snapshot !== initial) offer(snapshot)
                }
            })
            return initial
        }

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
