package io.github.fenrur.signal.impl

// An out-of-bounds raw access can trap on Wasm. Validate before any read or
// copy, using the size of the snapshot being edited on this update attempt.
internal fun checkIndex(index: Int, size: Int, allowEnd: Boolean = false) {
    if (index < 0 || index > size || (!allowEnd && index == size)) {
        throw IndexOutOfBoundsException("Index $index, size $size")
    }
}
