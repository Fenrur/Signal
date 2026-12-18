package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/** One memo table per top-level read, shared by every branch of a diamond. */
internal class ReadPass {
    private val seen = mutableMapOf<SignalKey, Snapshot<*>?>()
    private var epoch = SignalGraph.globalVersion.load()
    private var notifying = false
    private var idle: MutableList<FlattenSignal<*>>? = null

    // Cycle detection may need the value of a computed selector before the
    // selected path has been attached. If that path becomes active in this
    // pass, resample it with demand so its own inner edge is installed too.
    fun sampledWhileIdle(signal: FlattenSignal<*>) {
        val pending = idle ?: mutableListOf<FlattenSignal<*>>().also { idle = it }
        pending.add(signal)
    }

    // Only cursors opened during a batch need a second check. Public
    // delegates can suppress a whole round trip. A sampler can likewise
    // suppress a return to the primary seen by an earlier observer.
    private var observation: Observation? = null

    private class Observation {
        private val causes = mutableMapOf<SignalKey, List<AbstractComputedSignal.Input>>()
        var needsCheck = false
            private set

        fun record(frame: Frame) {
            val sampler = frame.signal is WithLatestFromSignal<*, *, *>
            val triggers = if (sampler) frame.inputs.take(1) else frame.inputs
            causes[frame.key] = triggers
            if (sampler || triggers.any { it.signal !is SourceSignalNode && it.signal !is ComputedSignalNode }) {
                needsCheck = true
            }
        }

        // Follow only notification edges. A newly readable secondary, even
        // behind a map, cannot trigger an outer withLatestFrom on its own.
        fun changed(signal: Signal<*>, pass: ReadPass): Boolean {
            val checked = mutableMapOf<SignalKey, Boolean>()
            val walk = DeepRecursiveFunction<Signal<*>, Boolean> { node ->
                val key = SignalKey(node)
                checked[key]?.let { return@DeepRecursiveFunction it }
                val inputs = causes[key] ?: return@DeepRecursiveFunction true
                val changed = inputs.any { input ->
                    callRecursive(input.signal) &&
                        !pass.read(input.signal).result.sameResult(input.snapshot.result)
                }
                checked[key] = changed
                changed
            }
            return walk(signal)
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
                observation?.record(frame)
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

        // A write during the pull was already checked against the captured
        // revisions. Guard only the gap after validation and an overlapping
        // batch. Do not retry for every unrelated write since the pull began.
        fun <T> forDelivery(signal: Signal<T>): Snapshot<T>? {
            lateinit var pass: ReadPass
            val snapshot = sampleNotification(signal) {
                pass = this
                read(signal)
            }
            return if (SignalGraph.isInBatch() || pass.epoch != SignalGraph.globalVersion.load()) null else snapshot
        }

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
            val (initial, cursor) = capture {
                val cursor = Observation()
                observation = cursor
                read(signal) to cursor
            }
            if (cursor.needsCheck) SignalGraph.scheduleEffect(object : EffectNode {
                override fun markPending() = true
                override fun execute() {
                    if (!active()) return
                    val snapshot = sampleNotification(signal) {
                        if (cursor.changed(signal, this)) read(signal) else initial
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
                    if (pass.idle?.any { it.hasDemand } == true) throw Retry()
                    return result
                } catch (_: Retry) {
                    // A newer revision won publication. Drop all captured inputs together.
                }
            }
        }
    }
}
