package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

// JS and Wasm have no shared identity hash primitive. Only use default
// identity hashes of final built-ins. External keys share a collision bucket.
internal actual fun signalIdentityHash(signal: Signal<*>): Int = when (signal) {
    is DefaultMutableSignal<*>, is DefaultSignal<*>, is MappedSignal<*, *>,
    is StateFlowSignal<*>, is MutableStateFlowSignal<*> -> signal.hashCode()
    else -> 0
}
