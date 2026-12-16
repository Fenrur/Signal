package io.github.fenrur.signal.impl

import io.github.fenrur.signal.UnSubscriber

/** Release every edge even if one of the source implementations throws. */
internal fun disposeAll(disposals: List<UnSubscriber>, cause: Throwable? = null) {
    var failure = cause
    for (dispose in disposals) {
        try {
            dispose()
        } catch (error: Throwable) {
            if (failure == null) failure = error else if (error !== failure) failure.addSuppressed(error)
        }
    }
    failure?.let { throw it }
}
