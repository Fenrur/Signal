package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/** One memo table per top-level read, shared by every branch of a diamond. */
internal class ReadPass {
    private val seen = mutableMapOf<SignalKey, Snapshot<*>?>()
    private var epoch = SignalGraph.globalVersion.load()

    @Suppress("UNCHECKED_CAST")
    fun <T> read(signal: Signal<T>): Snapshot<T> {
        val key = SignalKey(signal)
        val existing = seen[key]
        if (existing != null) return existing as Snapshot<T>
        check(!seen.containsKey(key)) { "Circular signal dependency" }
        seen[key] = null
        val snapshot = when (signal) {
            is AbstractComputedSignal<T> -> signal.evaluate(this)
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
        seen[key] = snapshot
        return snapshot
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
