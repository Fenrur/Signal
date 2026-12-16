package io.github.fenrur.signal.impl

import io.github.fenrur.signal.Signal

/** Signal implementations can define structural equality. Graph edges use identity. */
internal class SignalKey(val signal: Signal<*>) {
    override fun equals(other: Any?) = other is SignalKey && signal === other.signal
    override fun hashCode() = signal.hashCode()
}
