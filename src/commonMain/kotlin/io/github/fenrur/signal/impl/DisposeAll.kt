package io.github.fenrur.signal.impl

import io.github.fenrur.signal.UnSubscriber

/** Keep the first cause when cleanup or another effect also fails. */
internal fun Throwable?.withFailure(error: Throwable): Throwable {
    if (this == null) return error
    if (error !== this) addSuppressed(error)
    return this
}

/** Release every edge even if one of the source implementations throws. */
internal fun disposeAll(disposals: List<UnSubscriber>, cause: Throwable? = null) {
    var failure = cause
    for (dispose in disposals) {
        try {
            dispose()
        } catch (error: Throwable) {
            failure = failure.withFailure(error)
        }
    }
    failure?.let { throw it }
}
