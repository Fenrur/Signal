package io.github.fenrur.signal.impl

import kotlin.concurrent.atomics.*
import kotlin.jvm.JvmStatic

/**
 * A process-wide notification queue. Writes mark dependents during a batch.
 * The single consumer pauses whenever a batch opens, including while a
 * previously scheduled effect is running. Nested writes enqueue more work.
 * Explicit reads are immediate and are not transactional.
 */
object SignalGraph {

    /** A hint for detecting writes during an optimistic validation pass. */
    @JvmStatic
    val globalVersion = AtomicLong(0L)

    /**
     * Current batch depth. When > 0, effects are queued instead of executed immediately.
     */
    @JvmStatic
    private val batchDepth = AtomicInt(0)

    /**
     * Queue of effects pending execution at the end of the current batch.
     */
    @JvmStatic
    private val pendingEffects = ConcurrentQueue<EffectNode>()

    /**
     * Whether we're currently flushing effects. Prevents recursive flush.
     */
    @JvmStatic
    private val isFlushing = AtomicBoolean(false)

    internal fun deliveryDeferred(): Boolean = isInBatch() || isFlushing.load()

    /**
     * Executes a block within a batch context.
     *
     * Multiple signal mutations within the batch are grouped together.
     * Effects are only executed once at the end of the outermost batch,
     * seeing the final consistent state.
     *
     * Example:
     * ```kotlin
     * val a = mutableSignalOf(1)
     * val b = mutableSignalOf(10)
     * val c = combine(a, b) { x, y -> x + y }
     * val emissions = mutableListOf<Int>()
     * c.subscribe { r -> r.onSuccess { emissions.add(it) } }
     *
     * batch {
     *     a.value = 2
     *     b.value = 20
     * }
     * // emissions contains [11, 22]
     * ```
     *
     * @param block the code to execute within the batch
     * @return the result of the block
     */
    @JvmStatic
    inline fun <T> batch(crossinline block: () -> T): T {
        startBatch()
        val result = try {
            block()
        } catch (original: Throwable) {
            try {
                endBatch()
            } catch (flush: Throwable) {
                if (flush !== original) original.addSuppressed(flush)
            }
            throw original
        }
        endBatch()
        return result
    }

    /**
     * Starts a new batch level. Can be nested.
     */
    @JvmStatic
    fun startBatch() {
        batchDepth.incrementAndFetch()
    }

    /**
     * Ends the current batch level. When reaching 0, flushes all pending effects.
     */
    @JvmStatic
    fun endBatch() {
        while (true) {
            val depth = batchDepth.load()
            check(depth > 0) { "endBatch called without a matching startBatch" }
            if (!batchDepth.compareAndSet(depth, depth - 1)) continue
            if (depth == 1) {
                if (isFlushing.load()) graphContext.finishBatch()
                flushEffects()
            }
            return
        }
    }

    /**
     * Returns true if we're currently inside a batch.
     */
    @JvmStatic
    fun isInBatch(): Boolean = batchDepth.load() > 0

    /**
     * Schedules an effect to run at the end of the current batch.
     * If not in a batch, the effect runs immediately.
     */
    @JvmStatic
    fun scheduleEffect(effect: EffectNode) {
        if (effect.markPending()) pendingEffects.offer(effect)
        if (!isInBatch()) flushEffects()
    }

    internal fun enqueuePending(effect: EffectNode) = pendingEffects.offer(effect)

    private fun flushEffects() {
        // Recheck after releasing the consumer. A producer racing with an
        // empty poll may have seen isFlushing and left its work to us.
        var failure: Throwable? = null
        while (!isInBatch() && isFlushing.compareAndSet(false, true)) {
            try {
                while (!isInBatch()) {
                    val effect = pendingEffects.poll() ?: break
                    if (isInBatch()) {
                        pendingEffects.offer(effect)
                        break
                    }
                    try {
                        graphContext.execute(effect)
                    } catch (error: Throwable) {
                        // Surface unexpected failures only after independent work has run.
                        if (failure == null) failure = error else failure.addSuppressed(error)
                    }
                }
            } finally {
                isFlushing.store(false)
            }
            if (!pendingEffects.isNotEmpty()) break
        }
        failure?.let { throw it }
    }

    /**
     * Increments the global version and returns the new value.
     */
    @JvmStatic
    fun incrementGlobalVersion(): Long = globalVersion.incrementAndFetch()
}

/**
 * Flags representing the state of a computed signal's cached value.
 */
enum class SignalFlag {
    /**
     * The cached value is up-to-date. Can be returned immediately.
     */
    CLEAN,

    /**
     * A direct dependency has changed. Must recompute.
     */
    DIRTY,

    /**
     * An indirect dependency may have changed.
     * Need to validate dependencies before deciding whether to recompute.
     */
    MAYBE_DIRTY
}

/**
 * Interface for signals that can be marked dirty in the push phase.
 */
interface DirtyMarkable {
    fun markDirty()
    fun markMaybeDirty()
}

/**
 * Interface for effect nodes that can be scheduled for execution.
 */
interface EffectNode {
    fun markPending(): Boolean
    fun execute()
}

/**
 * Base interface for computed signals that participate in the dependency graph.
 */
interface ComputedSignalNode : DirtyMarkable {
    val version: Long
    fun validateAndGet(): Any?
    fun addTarget(target: DirtyMarkable)
    fun removeTarget(target: DirtyMarkable)
}

/**
 * Interface for source signals (MutableSignal) that can notify targets.
 */
interface SourceSignalNode {
    val version: Long
    fun addTarget(target: DirtyMarkable)
    fun removeTarget(target: DirtyMarkable)
}

/**
 * Top-level batch function for convenient access.
 */
inline fun <T> batch(crossinline block: () -> T): T = SignalGraph.batch(block)
