package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.UnSubscriber
import org.reactivestreams.Publisher
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription

/**
 * A hot [Publisher] of signal values. The first request receives the current
 * value. Later changes without outstanding demand are dropped.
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
    private var initial: T? = null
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
            signal.subscribe { result -> result.fold(::accept, ::terminate) }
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
            remove()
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
            firstRequest = false
            initial?.let { enqueue(it) }
            initial = null
        }
        drain()
    }

    private fun accept(item: T) {
        if (item == null) return terminate(NullPointerException("Reactive Streams forbids null elements"))
        synchronized(lock) {
            if (terminated) return
            if (firstRequest) {
                initial = item
                return
            }
            if (demand == 0L) return
            enqueue(item)
        }
        drain()
    }

    private fun enqueue(item: T) {
        if (demand != Long.MAX_VALUE) demand--
        queue.addLast(item)
    }

    private fun terminate(error: Throwable?) {
        val remove = synchronized(lock) {
            if (terminated) return
            terminated = true
            failure = error
            initial = null
            unsubscribe.also { unsubscribe = null }
        }
        remove?.invoke()
        drain()
    }

    override fun cancel() {
        val remove = synchronized(lock) {
            if (terminated) return
            terminated = true
            downstream = null
            initial = null
            queue.clear()
            unsubscribe.also { unsubscribe = null }
        }
        remove?.invoke()
    }

    private fun drain() {
        synchronized(lock) {
            if (draining) return
            draining = true
        }
        while (true) {
            val subscriber: Subscriber<in T>
            val next = synchronized(lock) {
                subscriber = downstream ?: return
                when {
                    queue.isNotEmpty() -> queue.removeFirst()
                    terminated -> {
                        downstream = null
                        null
                    }
                    else -> {
                        draining = false
                        return
                    }
                }
            }
            if (next == null) {
                val error = failure
                if (error == null) subscriber.onComplete() else subscriber.onError(error)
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
}
