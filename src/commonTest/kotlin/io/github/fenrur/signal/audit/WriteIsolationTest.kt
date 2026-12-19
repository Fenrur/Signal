package io.github.fenrur.signal.audit

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import kotlin.test.*

class WriteIsolationTest {
    private fun rejectedWrite(update: Boolean) {
        val raw = mutableSignalOf("2")
        val number = raw.bimap(String::toInt, Int::toString)
        val invalid = IllegalArgumentException("negative quantity")
        val positive = number.bimap({ it }, { next -> if (next < 0) throw invalid else next })
        val sibling = number.map { it * 5 }
        val parentEvents = mutableListOf<Result<Int>>()
        val childEvents = mutableListOf<Result<Int>>()
        val siblingEvents = mutableListOf<Result<Int>>()
        val stops = listOf(
            number.subscribe { parentEvents.add(it) },
            positive.subscribe { childEvents.add(it) },
            sibling.subscribe { siblingEvents.add(it) }
        )
        try {
            val result = runCatching {
                if (update) positive.update { -1 } else positive.value = -1
            }
            assertSame(invalid, result.exceptionOrNull())
            assertEquals("2", raw.value)
            val actual = listOf(parentEvents.toList(), siblingEvents.toList())
            val reads = listOf(runCatching { number.value }, runCatching { sibling.value })
            assertEquals(listOf(Result.success(2), Result.failure(invalid)), childEvents)
            positive.value = 2
            assertEquals(2, positive.value)
            assertEquals(listOf(Result.success(2), Result.failure(invalid), Result.success(2)), childEvents)
            assertEquals(listOf(listOf(Result.success(2)), listOf(Result.success(10))), actual,
                "A rejected conversion local to the child reached the parent or its sibling. Reads = $reads")
            assertEquals(listOf(Result.success(2), Result.success(10)), reads)
        } finally { stops.forEach { it() } }
    }

    @Test fun rejectedAssignmentIsLocal() = rejectedWrite(false)
    @Test fun rejectedAtomicUpdateIsLocal() = rejectedWrite(true)

    private fun failedEdit(projected: Boolean) {
        val raw = mutableSignalOf(listOf(1, 2))
        val view = if (projected) raw.bimap({ it }, { it }) else raw
        val seen = mutableListOf<Result<List<Int>>>()
        val cancel = view.subscribe { seen.add(it) }
        try {
            assertFailsWith<IndexOutOfBoundsException> { view.removeAt(8) }
            assertEquals(listOf(1, 2), raw.value)
            assertEquals(listOf(Result.success(listOf(1, 2))), seen,
                "Invalid index failed before either conversion rejected a value")
            assertEquals(listOf(1, 2), view.value)
        } finally { cancel() }
    }

    @Test fun invalidIndexLeavesPlainListUsable() = failedEdit(false)
    @Test fun invalidIndexLeavesIdentityViewUsable() = failedEdit(true)
}
