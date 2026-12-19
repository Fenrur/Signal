package io.github.fenrur.signal.impl

import io.github.fenrur.signal.MutableSignal

// An out-of-bounds raw access can trap on Wasm. Validate before any read or
// copy, using the size of the snapshot being edited on this update attempt.
internal fun checkIndex(index: Int, size: Int, allowEnd: Boolean = false) {
    if (index < 0 || index > size || (!allowEnd && index == size)) {
        throw IndexOutOfBoundsException("Index $index, size $size")
    }
}

// Arrays have no common indexed interface. Inline the type-specific operations
// so primitive elements stay unboxed, including the bit comparisons for floats.
internal inline fun <A> MutableSignal<A>.editArrayAt(
    index: Int,
    crossinline size: (A) -> Int,
    crossinline copy: (A) -> A,
    crossinline unchanged: (A) -> Boolean,
    crossinline write: (A) -> Unit
) {
    update { current ->
        checkIndex(index, size(current))
        if (unchanged(current)) current else copy(current).also { write(it) }
    }
}
