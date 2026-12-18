package io.github.fenrur.signal.audit

import io.github.fenrur.signal.operators.log
import io.github.fenrur.signal.signalOf
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import kotlin.test.Test
import kotlin.test.assertEquals

class LoggingContractTest {
    @Test
    fun logEscapesControlCharactersAndLimitsUntrustedFields() {
        val out = ByteArrayOutputStream()
        val original = System.out
        PrintStream(out, true, Charsets.UTF_8).use { capture ->
            try {
                System.setOut(capture)
                signalOf("x\r\ny\u001b\u2028").log("p\nq").close()
                signalOf("private").log("z".repeat(150)) { "x".repeat(1500) }.close()
            } finally {
                System.setOut(original)
            }
        }
        assertEquals(
            listOf("p\\nq: x\\r\\ny\\u001b\\u2028", "z".repeat(128) + "…: " + "x".repeat(1024) + "…"),
            out.toString(Charsets.UTF_8).trimEnd().lines()
        )
    }
}
