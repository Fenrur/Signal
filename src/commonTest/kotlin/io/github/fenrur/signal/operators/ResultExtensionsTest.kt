package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class ResultExtensionsTest {

    @Test
    fun `value failure and signal failure are distinct and reversible`() {
        val x = mutableSignalOf(Result.success(3))
        val success = x.isSuccess()
        val failure = x.isFailure()
        val value = x.getOrNull()
        val exception = x.exceptionOrNull()
        val events = mutableListOf<Int?>()
        val cancel = x.getOrThrow().subscribe { events.add(it.getOrNull()) }
        val fallback = x.getOrDefault(-1)
        val messageSize = x.getOrElse { it.message!!.length }
        val label = x.fold({ "ok $it" }, { "error" })
        val recovered = x.mapSuccess { it * 2 }.recover { -2 }
        assertEquals(6, recovered.value.getOrThrow())
        assertEquals("ok 3", label.value)
        assertNull(exception.value)
        val cause = IllegalStateException("oops")
        x.value = Result.failure(cause)
        assertTrue(failure.value)
        assertFalse(success.value)
        assertNull(value.value)
        assertSame(cause, exception.value)
        assertEquals(-1, fallback.value)
        assertEquals(4, messageSize.value)
        assertEquals("error", label.value)
        assertEquals(-2, recovered.value.getOrThrow())
        x.value = Result.success(5)
        cancel()
        assertTrue(success.value)
        assertEquals(5, value.value)
        assertEquals(listOf(3, null, 5), events)
    }
}
