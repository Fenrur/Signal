package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/** A public implementation can supply an unstable (or even throwing) hashCode. */
internal class SignalKey(val signal: Signal<*>) {
    override fun equals(other: Any?) = other is SignalKey && signal === other.signal
    override fun hashCode() = signalIdentityHash(signal)
}

internal expect fun signalIdentityHash(signal: Signal<*>): Int
