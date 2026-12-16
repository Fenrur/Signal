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
