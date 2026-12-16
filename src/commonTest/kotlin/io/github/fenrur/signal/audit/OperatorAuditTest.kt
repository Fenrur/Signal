package io.github.fenrur.signal.audit

import io.github.fenrur.signal.Signal
import io.github.fenrur.signal.batch
import io.github.fenrur.signal.impl.DirtyMarkable
import io.github.fenrur.signal.impl.SourceSignalNode
import io.github.fenrur.signal.mutableSignalOf
import io.github.fenrur.signal.signalOf
import io.github.fenrur.signal.operators.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class OperatorAuditTest {
    @Test
    fun rejectedConditionalUpdatePreservesRawRepresentation() {
        val raw = mutableSignalOf("001")
        val view = raw.bimap({ it.toInt() }, { it.toString() })
        val events = mutableListOf<String>()
        raw.subscribe { events.add(it.getOrThrow()) }
        view.updateIf({ false }, { 42 })
        view.update { it }
        assertEquals(listOf("001"), events)
        view.value = 1
        assertEquals(listOf("001", "1"), events)
    }

    @Test
    fun rejectedWritesRespectBatchesAndRecoverEvenAtTheSameValue() {
        val source = mutableSignalOf(1)
        val view = source.bimap({ it.toString() }, { it.toInt() })
        val other = mutableSignalOf(1)
        val direct = mutableListOf<Pair<String?, Int>>()
        val child = mutableListOf<Int?>()
        view.subscribe { direct.add(it.getOrNull() to other.value) }
        view.map { it.toInt() }.subscribe { child.add(it.getOrNull()) }
        batch {
            other.value = 2
            assertFailsWith<NumberFormatException> { view.value = "bad" }
            assertEquals(1, direct.size)
            other.value = 3
        }
        assertEquals(1, source.value)
        assertEquals(listOf("1" to 1, null to 3), direct)
        view.value = "1"
        assertEquals(listOf(1, null, 1), child)
        batch {
            assertFailsWith<NumberFormatException> { view.value = "bad" }
            view.value = "4"
        }
        assertEquals(listOf(1, null, 1, 4), child)
        assertEquals(listOf("1" to 1, null to 3, "1" to 3, "4" to 3), direct)
    }

    @Test
    fun lastWriteOfBatchDeterminesTheResultEvenWithoutAnInterveningRead() {
        val source = mutableSignalOf(0)
        val view = source.bimap({ it.toString() }, { it.toInt() })
        val events = mutableListOf<String?>()
        view.subscribe { events.add(it.getOrNull()) }
        batch {
            view.value = "1"
            assertFailsWith<NumberFormatException> { view.value = "bad" }
        }
        assertEquals(1, source.value)
        assertEquals(listOf("0", null), events)
        source.value = 2
        assertEquals(listOf("0", null, "2"), events)
    }

    @Test
    fun rejectedWriteDoesNotRequireAPreviousRead() {
        val source = mutableSignalOf(0)
        val view = source.bimap({ it.toString() }, { it.toInt() })
        assertFailsWith<NumberFormatException> { view.value = "bad" }
        assertFailsWith<NumberFormatException> { view.value }
        view.value = "0"
        assertEquals("0", view.value)
    }

    @Test
    fun filterNotNullRejectsInitialNull() {
        assertFailsWith<IllegalStateException> { mutableSignalOf<String?>(null).filterNotNull() }
    }

    @Test
    fun filterIsInstanceRejectsIncompatibleInitialValue() {
        assertFailsWith<IllegalStateException> { mutableSignalOf<Any>(42).filterIsInstance<String>() }
    }

    @Test
    fun bimapRecoversAfterConversionFailure() {
        val source = mutableSignalOf("1")
        val number = source.bimap({ it.toInt() }, { it.toString() })
        val received = mutableListOf<Int?>()
        number.subscribe { received.add(it.getOrNull()) }
        source.value = "invalid"
        source.value = "2"
        source.value = "3"
        assertEquals(listOf(1, null, 2, 3), received)
    }

    @Test
    fun withLatestFromFollowsEmissionsOfDerivedSource() {
        val input = mutableSignalOf(1)
        val parity = input.map { it % 2 }
        val other = mutableSignalOf(10)
        val received = mutableListOf<Pair<Int, Int>>()
        parity.withLatestFrom(other).subscribe { received.add(it.getOrThrow()) }
        other.value = 20
        input.value = 3 // Same parity, so no emission.
        input.value = 4
        assertEquals(listOf(1 to 10, 0 to 20), received)
    }

    @Test
    fun closingFlattenAfterOneReadReleasesInnerSignal() {
        val source = mutableSignalOf(0)
        var calls = 0
        val inner = source.map { calls++; it }
        val flat = signalOf(inner).flatten()
        assertEquals(0, flat.value)
        flat.close()
        val before = calls
        source.value = 1
        assertEquals(before, calls, "Inner signal is still observed after close()")
    }

    @Test
    fun failedSubscriptionReleasesUpstream() {
        val source = mutableSignalOf(0)
        var calls = 0
        val first = source.map { calls++; it }
        val last = first.map { it + 1 }
        assertFailsWith<IllegalStateException> {
            last.subscribe { error("Initial callback failed") }
        }
        val before = calls
        source.value = 1
        assertEquals(before, calls, "Failed initial callback left the upstream signal connected")
    }

    @Test
    fun runningReduceIncludesTheSeedOnce() {
        val source = mutableSignalOf(10)
        val received = mutableListOf<Int>()
        source.runningReduce { a, b -> a + b }.subscribe { received.add(it.getOrThrow()) }
        source.value = 5
        assertEquals(listOf(10, 15), received)
    }

    @Test
    fun scanAccumulatesObservedStates() {
        val source = mutableSignalOf(1)
        val cold = source.scan(0) { a, b -> a + b }
        val observed = source.scan(0) { a, b -> a + b }
        observed.subscribe { }
        source.value = 2
        source.value = 3
        assertEquals(6, observed.value)
        assertEquals(4, cold.value)
    }

    @Test
    fun rootVersionReadsStayBoundedForChainedDiamonds() {
        for (depth in listOf(4, 8, 12)) {
            var reads = 0
            val root = object : Signal<Int> by signalOf(1), SourceSignalNode {
                override val version: Long
                    get() {
                        reads++
                        return 1L
                    }
                override fun addTarget(target: DirtyMarkable) {}
                override fun removeTarget(target: DirtyMarkable) {}
            }
            var head: Signal<Int> = root
            repeat(depth) {
                val left = head.map { it + 1 }
                val right = head.map { it - 1 }
                head = combine(left, right) { a, b -> a + b }
            }
            reads = 0
            assertEquals(1 shl depth, head.value)
            assertTrue(reads <= 3, "Too many root version checks: $reads")
        }
    }
}
