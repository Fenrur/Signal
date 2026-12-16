package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.identityHashCode

@OptIn(ExperimentalNativeApi::class)
internal actual fun signalIdentityHash(signal: Signal<*>): Int = signal.identityHashCode()
