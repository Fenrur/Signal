package io.github.fenrur.signal

/**
 * Optional lifecycle contract implemented by built-in signals. Stream adapters
 * use it to complete on close without publishing a synthetic value.
 */
interface CloseObservable {
    /**
     * Run [listener] once at close, or immediately if already closed.
     * The returned function cancels this registration. Listener failures
     * are isolated so that they cannot prevent another listener's cleanup.
     */
    fun onClose(listener: () -> Unit): UnSubscriber
}
