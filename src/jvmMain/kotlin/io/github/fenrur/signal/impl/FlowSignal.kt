package io.github.fenrur.signal.impl

import io.github.fenrur.signal.CloseObservable
import io.github.fenrur.signal.Signal
import java.util.concurrent.Flow

/**
 * A [Signal] that subscribes lazily to a Java [Flow.Publisher].
 * Completion retains the last value. Failure is delivered to current and
 * future listeners and rethrown on value access. Without an initial value,
 * immediate reads require a first item. Empty completion fails with
 * [NoSuchElementException].
 */
class FlowSignal<T> private constructor(
    private val delegate: PublisherSignal<T>
) : Signal<T> by delegate, SourceSignalNode by delegate, CloseObservable by delegate {

    @Deprecated("Use withInitial or withoutInitial. Only withInitial supports an explicit null.")
    constructor(
        publisher: Flow.Publisher<T>,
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
        publisher: Flow.Publisher<T>,
        initial: Snapshot<T>?,
        request: Long
    ) : this(PublisherSignal(initial, request) { observer ->
        publisher.subscribe(object : Flow.Subscriber<T> {
            override fun onSubscribe(s: Flow.Subscription) = observer.onSubscribe(s::request, s::cancel)
            override fun onNext(item: T) = observer.onNext(item)
            override fun onError(t: Throwable) = observer.onError(t)
            override fun onComplete() = observer.onComplete()
        })
    })

    override fun toString(): String = delegate.describe("FlowSignal")

    companion object {
        fun <T> withInitial(publisher: Flow.Publisher<T>, initial: T, request: Long = Long.MAX_VALUE): FlowSignal<T> =
            FlowSignal(publisher, Snapshot(0, Result.success(initial)), request)

        fun <T> withoutInitial(publisher: Flow.Publisher<T>, request: Long = Long.MAX_VALUE): FlowSignal<T> =
            FlowSignal(publisher, null, request)
    }
}
