package io.github.fenrur.signal.impl

import io.github.fenrur.signal.bindableSignalOf
import io.github.fenrur.signal.operators.map
import io.github.fenrur.signal.operators.withLatestFrom
import kotlin.test.*

class WithLatestFromSignalTest {
    @Test
    fun mappedReadAndSubscriptionSampleTheCurrentSecondary() {
        val input = DefaultMutableSignal(1)
        val secondary = DefaultMutableSignal(10)
        val sum = input.map { it % 2 }.withLatestFrom(secondary) { x, y -> x + y }
        val early = mutableListOf<Int>()
        sum.map { it }.subscribe { early.add(it.getOrThrow()) }
        secondary.value = 20
        val late = mutableListOf<Int>()
        val mapped = sum.map { it }
        mapped.subscribe { late.add(it.getOrThrow()) }
        assertEquals(21, sum.value)
        assertEquals(sum.value, mapped.value)
        input.value = 3
        assertEquals(listOf(11), early)
        assertEquals(listOf(21), late)
        input.value = 4
        assertEquals(listOf(11, 20), early)
        assertEquals(listOf(21, 20), late)
    }

    @Test
    fun subscriptionMidBatchDoesNotFreezeTheSample() {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal(10)
        val sampled = a.withLatestFrom(b) { x, y -> x + y }
        val early = mutableListOf<Int>()
        val late = mutableListOf<Int>()
        sampled.subscribe { early.add(it.getOrThrow()) }
        batch {
            a.value = 2
            sampled.subscribe { late.add(it.getOrThrow()) }
            b.value = 20
            assertEquals(listOf(11), early)
            assertEquals(listOf(12), late)
        }
        assertEquals(22, sampled.value)
        assertEquals(listOf(11, 22), early)
        assertEquals(listOf(12, 22), late)
    }


    @Test
    fun `a return to the original sample only notifies the late subscriber`() {
        val primary = DefaultMutableSignal(1)
        val secondary = DefaultMutableSignal(10)
        val sum = primary.withLatestFrom(secondary) { a, b -> a + b }
        val first = mutableListOf<Int>()
        val second = mutableListOf<Int>()
        sum.subscribe { first.add(it.getOrThrow()) }
        secondary.value = 20
        sum.subscribe { second.add(it.getOrThrow()) }
        primary.value = -9
        assertEquals(listOf(11), first)
        assertEquals(listOf(21, 11), second)
    }


    @Test
    fun `a late subscriber samples both inputs without changing earlier deliveries`() {
        val primary = DefaultMutableSignal(1)
        val secondary = DefaultMutableSignal(10)
        val combined = primary.withLatestFrom(secondary)
        val first = mutableListOf<Pair<Int, Int>>()
        val second = mutableListOf<Pair<Int, Int>>()
        combined.subscribe { first.add(it.getOrThrow()) }
        secondary.value = 20
        combined.subscribe { second.add(it.getOrThrow()) }
        primary.value = 2
        assertEquals(listOf(1 to 10, 2 to 20), first)
        assertEquals(listOf(1 to 20, 2 to 20), second)
    }

    @Test
    fun `a sampled input cannot be rebound to the result`() {
        val primary = DefaultMutableSignal(1)
        val secondary = bindableSignalOf(initialValue = 2)
        val result = primary.withLatestFrom(secondary) { a, b -> a + b }

        assertFailsWith<IllegalStateException> { secondary.bindTo(result) }
        assertEquals(3, result.value)
    }

    @Test
    fun `fresh reads do not trigger emissions when the derived primary is unchanged`() {
        val input = DefaultMutableSignal(1)
        val primary = input.map { it % 2 }
        val other = DefaultMutableSignal(10)
        val combined = primary.withLatestFrom(other)
        val values = mutableListOf<Pair<Int, Int>>()
        combined.subscribe { values.add(it.getOrThrow()) }

        other.value = 20
        assertEquals(1 to 20, combined.value)
        input.value = 3
        assertEquals(listOf(1 to 10), values)

        input.value = 4
        assertEquals(listOf(1 to 10, 0 to 20), values)
    }

    @Test
    fun `withLatestFrom signal returns combined initial value`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }

        assertEquals(110, combined.value)
    }

    @Test
    fun `withLatestFrom signal emits when source changes`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }
        val values = mutableListOf<Int>()

        combined.subscribe { it.onSuccess { v -> values.add(v) } }
        values.clear()

        source.value = 20

        assertEquals(listOf(120), values) // 20 + 100
    }

    @Test
    fun `withLatestFrom signal does not emit when only other changes`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }
        val values = mutableListOf<Int>()

        combined.subscribe { it.onSuccess { v -> values.add(v) } }
        values.clear()

        other.value = 200 // Should NOT trigger emission

        assertTrue(values.isEmpty())
    }

    @Test
    fun `withLatestFrom signal samples latest from other on source change`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }
        val values = mutableListOf<Int>()

        combined.subscribe { it.onSuccess { v -> values.add(v) } }
        values.clear()

        other.value = 200 // Change other first
        source.value = 20 // Now source triggers with latest from other

        assertEquals(listOf(220), values) // 20 + 200
    }

    @Test
    fun `withLatestFrom signal value reflects current state`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }

        assertEquals(110, combined.value)

        other.value = 200
        assertEquals(210, combined.value) // Reading value samples current state

        source.value = 20
        assertEquals(220, combined.value)
    }

    @Test
    fun `withLatestFrom signal with pair combiner`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal("hello")
        val combined = source.withLatestFrom(other) { a, b -> a to b }

        assertEquals(10 to "hello", combined.value)

        source.value = 20
        assertEquals(20 to "hello", combined.value)

        other.value = "world"
        source.value = 30
        assertEquals(30 to "world", combined.value)
    }

    @Test
    fun `withLatestFrom signal multiple source changes`() {
        val source = DefaultMutableSignal(1)
        val other = DefaultMutableSignal(10)
        val combined = source.withLatestFrom(other) { a, b -> a * b }
        val values = mutableListOf<Int>()

        combined.subscribe { it.onSuccess { v -> values.add(v) } }

        source.value = 2
        source.value = 3
        source.value = 4

        assertEquals(listOf(10, 20, 30, 40), values) // Initial and updates
    }

    @Test
    fun `withLatestFrom signal closes properly`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }

        assertFalse(combined.isClosed)

        combined.close()

        assertTrue(combined.isClosed)
    }

    @Test
    fun `withLatestFrom signal stops receiving after close`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }
        val values = mutableListOf<Int>()

        combined.subscribe { it.onSuccess { v -> values.add(v) } }
        combined.close()
        values.clear()

        source.value = 20

        assertTrue(values.isEmpty())
    }

    @Test
    fun `unsubscribe stops receiving notifications`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }
        val values = mutableListOf<Int>()

        val unsubscribe = combined.subscribe { it.onSuccess { v -> values.add(v) } }
        values.clear()

        source.value = 20
        unsubscribe()
        source.value = 30

        assertEquals(listOf(120), values)
    }

    @Test
    fun `subscribe on closed signal returns no-op unsubscriber`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }
        combined.close()

        val values = mutableListOf<Int>()
        val unsubscribe = combined.subscribe { it.onSuccess { v -> values.add(v) } }

        assertTrue(values.isEmpty())
        unsubscribe() // Should not throw
    }

    @Test
    fun `multiple subscribers receive same notifications`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }
        val values1 = mutableListOf<Int>()
        val values2 = mutableListOf<Int>()

        combined.subscribe { it.onSuccess { v -> values1.add(v) } }
        combined.subscribe { it.onSuccess { v -> values2.add(v) } }
        values1.clear()
        values2.clear()

        source.value = 20

        assertEquals(listOf(120), values1)
        assertEquals(listOf(120), values2)
    }

    @Test
    fun `withLatestFrom with different types`() {
        val source = DefaultMutableSignal(5)
        val other = DefaultMutableSignal(listOf("a", "b", "c"))
        val combined = source.withLatestFrom(other) { index, list ->
            list.getOrNull(index) ?: "N/A"
        }

        combined.subscribe { }

        assertEquals("N/A", combined.value) // index 5 out of bounds

        source.value = 1
        assertEquals("b", combined.value)

        other.value = listOf("x", "y", "z")
        source.value = 2
        assertEquals("z", combined.value)
    }

    @Test
    fun `toString shows state without the value`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }

        assertFalse(combined.toString().contains("110"))
        assertTrue(combined.toString().contains("isClosed=false"))
        assertTrue(combined.toString().contains("WithLatestFromSignal"))
    }
}
