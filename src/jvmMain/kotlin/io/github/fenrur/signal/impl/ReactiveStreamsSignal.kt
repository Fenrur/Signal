package io.github.fenrur.signal.impl

import io.github.fenrur.signal.CloseObservable
import io.github.fenrur.signal.Signal
import org.reactivestreams.Publisher
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription

/**
 * A [Signal] that subscribes lazily to a Reactive Streams [Publisher].
 * Completion retains the last value. Failure is delivered to current and
 * future listeners and rethrown on value access. Without an initial value,
 * immediate reads require a first item. Empty completion fails with
 * [NoSuchElementException].
 */
class ReactiveStreamsSignal<T> private constructor(
    private val delegate: PublisherSignal<T>
) : Signal<T> by delegate, SourceSignalNode by delegate, CloseObservable by delegate {

    @Deprecated("Use withInitial or withoutInitial. Only withInitial supports an explicit null.")
    constructor(
        publisher: Publisher<T>,
        initial: T? = null,
        hasInitial: Boolean = initial != null,
        request: Long = Long.MAX_VALUE
    ) : this(
        publisher,
        if (hasInitial) Snapshot(0, Result.success(requireNotNull(initial) {
            "Use withInitial for a nullable initial value"
        })) else null,
        request
    )

    private constructor(
        publisher: Publisher<T>,
        initial: Snapshot<T>?,
        request: Long
    ) : this(PublisherSignal(initial, request) { observer ->
        publisher.subscribe(object : Subscriber<T> {
            override fun onSubscribe(s: Subscription) = observer.onSubscribe(s::request, s::cancel)
            override fun onNext(item: T) = observer.onNext(item)
            override fun onError(t: Throwable) = observer.onError(t)
            override fun onComplete() = observer.onComplete()
        })
    })

    override fun toString(): String = delegate.describe("ReactiveStreamsSignal")

    companion object {
        fun <T> withInitial(publisher: Publisher<T>, initial: T, request: Long = Long.MAX_VALUE): ReactiveStreamsSignal<T> =
            ReactiveStreamsSignal(publisher, Snapshot(0, Result.success(initial)), request)

        fun <T> withoutInitial(publisher: Publisher<T>, request: Long = Long.MAX_VALUE): ReactiveStreamsSignal<T> =
            ReactiveStreamsSignal(publisher, null, request)
    }
}
