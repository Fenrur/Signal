package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

internal actual fun signalIdentityHash(signal: Signal<*>): Int = System.identityHashCode(signal)
