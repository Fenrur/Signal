import io.github.fenrur.signal.*
import io.github.fenrur.signal.impl.DefaultBindableMutableSignal

fun bindingTypes() {
    val strings = mutableSignalOf("start")
    val proxy = bindableMutableSignalOf<Any>()
    proxy.bindTo(strings) // error ARGUMENT_TYPE_MISMATCH
    val parent: BindableSignal<Any> = proxy // error INITIALIZER_TYPE_MISMATCH
    DefaultBindableMutableSignal<Any>().bindTo(strings) // error ARGUMENT_TYPE_MISMATCH
    bindableMutableSignalOf<Int>().bindTo(signalOf(42)) // error ARGUMENT_TYPE_MISMATCH

    val readOnly: BindingView<Any> = bindableMutableSignalOf<String>()
    bindableSignalOf<Any>().bindTo(strings)
    bindableMutableSignalOf<String>().bindTo(strings)
    proxy.bindTo(mutableSignalOf<Any>(42))
}

fun adapterTypes(jdk: java.util.concurrent.Flow.Publisher<String>, rs: org.reactivestreams.Publisher<String>) {
    io.github.fenrur.signal.impl.FlowSignal.withInitial<String>(jdk, null) // error NULL_FOR_NONNULL_TYPE
    io.github.fenrur.signal.impl.ReactiveStreamsSignal.withInitial<String>(rs, null) // error NULL_FOR_NONNULL_TYPE
    jdk.asJdkPublisher(initial = null) // error NULL_FOR_NONNULL_TYPE
    rs.asSignal(initial = null) // error NULL_FOR_NONNULL_TYPE
}
