package io.github.fenrur.signal

import java.util.concurrent.Flow
import java.util.function.Consumer

/**
 * Java entry points with JDK-only callback and publisher types. Reflection
 * on this class works when the optional Reactive Streams API is absent.
 */
object JdkSignals {
    /** A lazy adapter without an initial value. */
    @JvmStatic
    fun <T> fromPublisher(publisher: Flow.Publisher<T>): Signal<T> = publisher.asJdkPublisher()

    /** A lazy adapter with an explicit initial value. */
    @JvmStatic
    fun <T> fromPublisher(publisher: Flow.Publisher<T>, initial: T): Signal<T> =
        publisher.asJdkPublisher(initial = initial)

    /** Deliver each result to exactly one callback. Close the handle to unsubscribe. */
    @JvmStatic
    fun <T> subscribe(
        signal: Signal<T>,
        onValue: Consumer<in T>,
        onFailure: Consumer<in Throwable>
    ): AutoCloseable {
        val cancel = signal.subscribe { it.fold(onValue::accept, onFailure::accept) }
        return AutoCloseable { cancel() }
    }
}
