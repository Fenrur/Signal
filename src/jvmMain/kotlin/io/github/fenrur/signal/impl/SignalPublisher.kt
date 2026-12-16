package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.UnSubscriber
import org.reactivestreams.Publisher
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription

/**
 * A hot [Publisher] of signal values. The first request receives the current
 * value. Later changes without outstanding demand are dropped. While a
 * consumer is busy, up to 256 values wait in order. At capacity, only the
 * last waiting slot is replaced by the newest value.
 *
 * A failure or null value terminates the subscription. [Signal] has no close
 * callback, so closure can be detected on subscription and subsequent requests.
 */
class SignalPublisher<T>(private val signal: Signal<T>) : Publisher<T> {
    override fun subscribe(subscriber: Subscriber<in T>) {
        SignalSubscription(signal, subscriber).start()
    }
}

/**
 * Reserve demand and enqueue deliveries under the same lock. Only one caller
 * drains the queue, always outside the lock, including for reentrant requests.
 */
private class SignalSubscription<T>(
    private val signal: Signal<T>,
    private var downstream: Subscriber<in T>?
) : Subscription {
    private val lock = Any()
    private val queue = ArrayDeque<T>()
    private var demand = 0L
    private var firstRequest = true
    private var received = false
    private var sampling = false
    private var sampleInvalidated = false
    private var cursor: Snapshot<T>? = null
    private var unsubscribe: UnSubscriber? = null
    private var draining = true // Defer all callbacks until onSubscribe returns.
    private var terminated = false
    private var failure: Throwable? = null

    fun start() {
        downstream!!.onSubscribe(this)
        synchronized(lock) { draining = false }
        drain()
        if (synchronized(lock) { terminated }) return
        if (signal.isClosed) return terminate(null)

        val remove = try {
            signal.subscribe(object : (Result<T>) -> Unit, RevisionListener<T> {
                override fun onRevision(snapshot: Snapshot<T>) = accept(snapshot)
                override fun invoke(result: Result<T>) = accept(Snapshot(0, result))
            })
        } catch (error: Throwable) {
            terminate(error)
            return
        }

        // Initial delivery may have cancelled or failed before subscribe returned.
        val detach = synchronized(lock) {
            if (!terminated) unsubscribe = remove
            terminated
        }
        if (detach) {
            detach(remove)
        } else if (signal.isClosed) {
            terminate(null)
        }
    }

    override fun request(n: Long) {
        if (n <= 0L) return terminate(IllegalArgumentException("Request must be positive"))
        if (signal.isClosed) return terminate(null)
        synchronized(lock) {
            if (terminated) return
            demand = if (n >= Long.MAX_VALUE - demand) Long.MAX_VALUE else demand + n
            if (!firstRequest) return
            firstRequest = false
            // A request from onSubscribe precedes registration. Once registered
            // a value may be readable even if a batch delays the first callback.
            if (!received && unsubscribe == null) return
            sampling = true
        }

        // Reading can synchronously publish a StateFlow change. Never hold the
        // subscription lock across user code or charge demand for that echo.
        while (true) {
            val current = try {
                ReadPass.observe(signal, { synchronized(lock) { !terminated } }, ::accept)
            } catch (error: Throwable) {
                return terminate(error)
            }
            val retry = synchronized(lock) {
                if (terminated) return
                if (sampleInvalidated) {
                    sampleInvalidated = false
                    true
                } else {
                    sampling = false
                    if (!received && current.result.exceptionOrNull() is AwaitingPublisherValue) return
                    cursor = current
                    current.result.getOrNull()?.let { enqueue(it) }
                    false
                }
            }
            if (retry) continue
            if (current.result.getOrNull() == null) return terminate(current.result.exceptionOrNull() ?: nullElement())
            drain()
            return
        }
    }

    private fun nullElement() = NullPointerException("Reactive Streams forbids null elements")

    private fun accept(snapshot: Snapshot<T>) {
        val item = snapshot.result.getOrNull() ?: return terminate(snapshot.result.exceptionOrNull() ?: nullElement())
        val previous = synchronized(lock) {
            if (terminated) return
            received = true
            if (firstRequest) return
            if (sampling) {
                sampleInvalidated = true
                return
            }
            val old = cursor
            // Version zero also represents unversioned third-party callbacks.
            if (old != null && snapshot.version > 0 && snapshot.version <= old.version) return
            cursor = snapshot
            old
        }
        // Signal serializes each subscription. Keep application equals outside the lock.
        if (previous != null && previous.result.sameResult(snapshot.result)) return
        synchronized(lock) {
            if (terminated || demand == 0L) return
            enqueue(item)
        }
        drain()
    }

    private fun enqueue(item: T) {
        if (queue.size == MAX_PENDING) {
            // This slot already holds one credit. Preserve the FIFO prefix.
            queue.removeLast()
        } else if (demand != Long.MAX_VALUE) demand--
        queue.addLast(item)
    }

    private fun detach(remove: UnSubscriber?) {
        // A broken source must not prevent the terminal callback or make
        // cancel/request throw. Ownership of the handle has already been cleared.
        if (remove != null) runCatching { remove() }
    }

    private fun terminate(error: Throwable?) {
        val remove = synchronized(lock) {
            if (terminated) return
            terminated = true
            failure = error
            cursor = null
            unsubscribe.also { unsubscribe = null }
        }
        detach(remove)
        drain()
    }

    override fun cancel() {
        val remove = synchronized(lock) {
            // A terminal event may still be queued behind an in-flight onNext.
            // Only a detached downstream has cancelled or claimed that event.
            if (downstream == null) return
            terminated = true
            downstream = null
            failure = null
            cursor = null
            queue.clear()
            unsubscribe.also { unsubscribe = null }
        }
        detach(remove)
    }

    private fun drain() {
        synchronized(lock) {
            if (draining) return
            draining = true
        }
        while (true) {
            val subscriber: Subscriber<in T>
            var error: Throwable? = null
            val next = synchronized(lock) {
                subscriber = downstream ?: return
                when {
                    queue.isNotEmpty() -> queue.removeFirst()
                    terminated -> {
                        downstream = null
                        error = failure
                        failure = null
                        null
                    }
                    else -> {
                        draining = false
                        return
                    }
                }
            }
            if (next == null) {
                runCatching {
                    error?.let(subscriber::onError) ?: subscriber.onComplete()
                }
                return
            }
            try {
                subscriber.onNext(next)
            } catch (_: Throwable) {
                // A throwing subscriber has violated its contract. Stop sending.
                cancel()
                return
            }
        }
    }

    private companion object {
        const val MAX_PENDING = 256
    }
}
