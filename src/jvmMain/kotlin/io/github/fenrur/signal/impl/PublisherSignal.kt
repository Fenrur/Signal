package io.github.fenrur.signal.impl

import io.github.fenrur.signal.CloseObservable
import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.SubscribeListener
import io.github.fenrur.signal.UnSubscriber
import java.util.concurrent.atomic.AtomicBoolean

// Readable failures are terminal. This one transient state must preserve
// demand even through a public Signal facade that delegates value and subscribe.
internal class AwaitingPublisherValue : IllegalStateException(
    "Publisher has no value yet. Supply an initial value for immediate reads"
)

/**
 * Shared lifecycle for the JDK Flow and Reactive Streams adapters. The protocol
 * boundary deliberately references neither optional API.
 *
 * One connection is shared while listeners or graph targets exist. Cancelling
 * the last observer invalidates that connection, including late onSubscribe
 * calls. Completion retains the last value. Failure retains the terminal error.
 */
internal class PublisherSignal<T>(
    initial: Snapshot<T>?,
    private val request: Long,
    private val connect: (Observer<T>) -> Unit
) : Signal<T>, SourceSignalNode, CloseObservable {

    interface Observer<T> {
        fun onSubscribe(request: (Long) -> Unit, cancel: () -> Unit)
        fun onNext(item: T)
        fun onError(error: Throwable)
        fun onComplete()
    }

    private val lock = Any()
    private val listeners = ListenerList<T>(::disconnectIfIdle)
    private val targets = CopyOnWriteArrayList<DirtyMarkable>()
    private var active: Connection? = null
    private var finished = false

    @Volatile
    override var isClosed = false
        private set

    @Volatile
    // null means waiting. An initial null is a *present* successful snapshot.
    private var current: Snapshot<T>? = initial

    override val version: Long get() = current?.version ?: 0L

    override val value: T
        get() {
            val state = current ?: throw AwaitingPublisherValue()
            return state.result.getOrThrow()
        }

    private val listenerEffect = object : EffectNode {
        private val pending = AtomicBoolean()

        override fun markPending(): Boolean = pending.compareAndSet(false, true)

        override fun execute() {
            pending.set(false)
            val sampled = current ?: return
            if (isClosed) return
            if (SignalGraph.isInBatch() || current !== sampled) SignalGraph.scheduleEffect(this)
            else listeners.emit(sampled)
        }
    }

    private inner class Connection : Observer<T> {
        var cancel: UnSubscriber? = null

        override fun onSubscribe(request: (Long) -> Unit, cancel: () -> Unit) {
            val accept = synchronized(lock) {
                if (active !== this || this.cancel != null) false
                else {
                    this.cancel = cancel
                    true
                }
            }
            // request() can emit synchronously, including onError or onComplete.
            if (!accept) return cancel()
            try {
                request(this@PublisherSignal.request)
            } catch (error: Throwable) {
                abort(error)
            }
        }

        override fun onNext(item: T) {
            // An explicit nullable seed is valid. Neither inbound protocol
            // permits a null element, even for a nullable signal.
            if (item == null) abort(NullPointerException("Publisher emitted a null element"))
            else publish(Result.success(item))
        }

        override fun onError(error: Throwable) = publish(Result.failure(error))

        // A throwing subscribe/request has not sent a normal terminal event.
        // Cancel any upstream subscription acquired before the exception.
        fun abort(error: Throwable) = publish(Result.failure(error), cancelUpstream = true)

        override fun onComplete() {
            synchronized(lock) {
                if (active !== this) return
                finish()
                if (current != null) return
                current = Snapshot(1, Result.failure(NoSuchElementException("Publisher completed without a value")))
            }
            notifyObservers()
        }

        private fun finish() {
            finished = true
            active = null
            cancel = null
        }

        private fun publish(result: Result<T>, cancelUpstream: Boolean = false) {
            while (true) {
                val previous = synchronized(lock) {
                    if (active !== this) return
                    current
                }
                // Application equality can block, close this signal, or cause a
                // nested publication. Commit only against the state we compared.
                val equal = previous != null && previous.result.sameResult(result)
                var cleanup: UnSubscriber? = null
                val committed = synchronized(lock) {
                    if (active !== this) return
                    if (current !== previous) false
                    else {
                        if (equal) return
                        if (cancelUpstream) cleanup = cancel
                        if (result.isFailure) finish()
                        current = Snapshot(version + 1, result)
                        true
                    }
                }
                if (!committed) continue
                try {
                    cleanup?.invoke()
                } finally {
                    notifyObservers()
                }
                return
            }
        }

        private fun notifyObservers() {
            SignalGraph.incrementGlobalVersion()
            batch {
                for (target in targets) target.markDirty()
                if (!listeners.isEmpty) SignalGraph.scheduleEffect(listenerEffect)
            }
        }
    }

    private fun ensureSubscribed() {
        val connection = synchronized(lock) {
            if (isClosed || finished || active != null || (listeners.isEmpty && targets.isEmpty())) return
            Connection().also { active = it }
        }
        try {
            connect(connection)
        } catch (error: Throwable) {
            connection.abort(error)
        }
    }

    private fun disconnectIfIdle() {
        val cancel = synchronized(lock) {
            if (!listeners.isEmpty || targets.isNotEmpty()) return
            active?.cancel.also { active = null }
        }
        cancel?.invoke()
    }

    override fun onClose(listener: () -> Unit): UnSubscriber = listeners.closeListeners.register(listener)

    override fun subscribe(listener: SubscribeListener<T>): UnSubscriber {
        if (isClosed) return {}
        // Register before requesting. A synchronous publisher may deliver
        // multiple items and a terminal signal before connect() returns.
        val remove = try {
            listeners.subscribe(listener) { if (isClosed) null else current }
        } catch (error: Throwable) {
            // The initial callback may have removed the last other listener.
            disposeAll(listOf(::disconnectIfIdle), error)
            throw error
        }
        if (isClosed) {
            remove()
            return {}
        }
        ensureSubscribed()
        return {
            remove()
            disconnectIfIdle()
        }
    }

    override fun addTarget(target: DirtyMarkable) {
        synchronized(lock) {
            if (isClosed) return
            targets += target
        }
        ensureSubscribed()
    }

    override fun removeTarget(target: DirtyMarkable) {
        targets -= target
        disconnectIfIdle()
    }

    override fun close() {
        val cancel = synchronized(lock) {
            if (isClosed) return
            isClosed = true
            targets.clear()
            active?.cancel.also { active = null }
        }
        listeners.clear()
        cancel?.invoke()
    }

    fun describe(name: String): String = "$name(version=$version, isClosed=$isClosed)"
}
