package io.github.fenrur.signal.reactive

import io.github.fenrur.signal.asReactiveStreamsPublisher
import io.github.fenrur.signal.mutableSignalOf
import org.reactivestreams.Publisher
import org.reactivestreams.tck.PublisherVerification
import org.reactivestreams.tck.TestEnvironment
import kotlin.test.Test

/**
 * Run the Reactive Streams TCK checks that require neither a finite publisher
 * nor a data generator. A signal receives subsequent values from its writers.
 */
class SignalPublisherProtocolTest {
    private val verifier = object : PublisherVerification<Int>(TestEnvironment(500, 50)) {
        override fun createPublisher(elements: Long): Publisher<Int> =
            mutableSignalOf(0).asReactiveStreamsPublisher()

        override fun createFailedPublisher(): Publisher<Int>? = null
        override fun maxElementsFromPublisher(): Long = Long.MAX_VALUE
    }

    @Test
    fun rejectsNullSubscriber() = verifier.required_spec109_subscribeThrowNPEOnNullSubscriber()

    @Test
    fun firstSignalIsOnSubscribe() = verifier.required_spec109_mustIssueOnSubscribeForNonNullSubscriber()

    @Test
    fun ignoresRequestsAfterCancellation() =
        verifier.required_spec306_afterSubscriptionIsCancelledRequestMustBeNops()

    @Test
    fun cancellationIsIdempotent() =
        verifier.required_spec307_afterSubscriptionIsCancelledAdditionalCancelationsMustBeNops()

    @Test
    fun rejectsZeroDemand() = verifier.required_spec309_requestZeroMustSignalIllegalArgumentException()

    @Test
    fun rejectsNegativeDemand() =
        verifier.required_spec309_requestNegativeNumberMustSignalIllegalArgumentException()
}
