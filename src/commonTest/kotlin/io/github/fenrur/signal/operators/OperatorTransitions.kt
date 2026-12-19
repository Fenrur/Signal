package io.github.fenrur.signal.operators

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** Keep one view alive and check delivery before an explicit read can refresh it. */
internal class OperatorTransitions<T>(private val before: T, private val after: T) {
    fun <R> check(label: String, build: (Signal<T>) -> Signal<R>, reference: (T) -> R) {
        val x = mutableSignalOf(before)
        val view = build(x)
        val a = reference(before)
        val b = reference(after)
        assertNotEquals(a, b, "Inputs must distinguish $label")
        val results = mutableListOf<Result<R>>()
        val stop = view.subscribe { results.add(it) }
        try {
            assertEquals(listOf(Result.success(a)), results, "$label initially")
            x.value = after
            assertEquals(listOf(Result.success(a), Result.success(b)), results, "$label after update")
            assertEquals(b, view.value, label)
            x.value = before
            assertEquals(listOf(a, b, a), results.map { it.getOrThrow() }, "$label after return")
        } finally {
            stop()
        }
        x.value = after
        assertEquals(3, results.size, "$label after unsubscribe")
    }
}
