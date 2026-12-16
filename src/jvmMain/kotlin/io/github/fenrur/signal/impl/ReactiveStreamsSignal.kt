package io.github.fenrur.signal.impl

import io.github.fenrur.signal.CloseObservable
import io.github.fenrur.signal.Signal
import org.reactivestreams.Publisher
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription

/**
 * A [Signal] that subscribes lazily to a Reactive Streams [Publisher].
 * Completion retains the last value. Failure is delivered to current and
 * future listeners and rethrown on value access.
 */
class ReactiveStreamsSignal<T> private constructor(
    private val delegate: PublisherSignal<T>
) : Signal<T> by delegate, SourceSignalNode by delegate, CloseObservable by delegate {

    constructor(
        publisher: Publisher<T>,
        initial: T? = null,
        hasInitial: Boolean = initial != null,
        request: Long = Long.MAX_VALUE
    ) : this(PublisherSignal(initial, hasInitial, request) { observer ->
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
            ReactiveStreamsSignal(publisher, initial, true, request)

        fun <T> withoutInitial(publisher: Publisher<T>, request: Long = Long.MAX_VALUE): ReactiveStreamsSignal<T> =
            ReactiveStreamsSignal(publisher, null, false, request)
    }
}
