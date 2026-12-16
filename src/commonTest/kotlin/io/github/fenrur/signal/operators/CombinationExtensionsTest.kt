package io.github.fenrur.signal.operators

import io.github.fenrur.signal.impl.DefaultMutableSignal
import kotlin.test.*

class CombinationExtensionsTest {

    @Test
    fun `combine2 combines two signals`() {
        val a = DefaultMutableSignal(10)
        val b = DefaultMutableSignal(20)
        val combined = combine(a, b) { x, y -> x + y }

        assertEquals(30, combined.value)
    }

    @Test
    fun `combine3 combines three signals`() {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal(2)
        val c = DefaultMutableSignal(3)
        val combined = combine(a, b, c) { x, y, z -> x + y + z }

        assertEquals(6, combined.value)
    }

    @Test
    fun `combine4 combines four signals`() {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal(2)
        val c = DefaultMutableSignal(3)
        val d = DefaultMutableSignal(4)
        val combined =
            combine(a, b, c, d) { w, x, y, z -> w + x + y + z }

        assertEquals(10, combined.value)
    }

    @Test
    fun `combine5 combines five signals`() {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal(2)
        val c = DefaultMutableSignal(3)
        val d = DefaultMutableSignal(4)
        val e = DefaultMutableSignal(5)
        val combined = combine(
            a,
            b,
            c,
            d,
            e
        ) { v, w, x, y, z -> v + w + x + y + z }

        assertEquals(15, combined.value)
    }

    @Test
    fun `combine6 combines six signals`() {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal(2)
        val c = DefaultMutableSignal(3)
        val d = DefaultMutableSignal(4)
        val e = DefaultMutableSignal(5)
        val f = DefaultMutableSignal(6)
        val combined = combine(
            a,
            b,
            c,
            d,
            e,
            f
        ) { u, v, w, x, y, z -> u + v + w + x + y + z }

        assertEquals(21, combined.value)
    }

    @Test
    fun `zip combines two signals into pair`() {
        val a = DefaultMutableSignal(10)
        val b = DefaultMutableSignal("hello")
        val zipped = zip(a, b)

        assertEquals(10 to "hello", zipped.value)
    }

    @Test
    fun `zip updates when either signal changes`() {
        val a = DefaultMutableSignal(10)
        val b = DefaultMutableSignal("hello")
        val zipped = zip(a, b)

        a.value = 20
        assertEquals(20 to "hello", zipped.value)

        b.value = "world"
        assertEquals(20 to "world", zipped.value)
    }

    @Test
    fun `zip3 combines three signals into triple`() {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal("two")
        val c = DefaultMutableSignal(3.0)
        val zipped = zip(a, b, c)

        assertEquals(Triple(1, "two", 3.0), zipped.value)
    }

    @Test
    fun `zip4 combines four signals into Tuple4`() {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal("two")
        val c = DefaultMutableSignal(3.0)
        val d = DefaultMutableSignal(true)
        val zipped = zip(a, b, c, d)

        assertEquals(Tuple4(1, "two", 3.0, true), zipped.value)
    }

    @Test
    fun `zip5 combines five signals into Tuple5`() {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal("two")
        val c = DefaultMutableSignal(3.0)
        val d = DefaultMutableSignal(true)
        val e = DefaultMutableSignal('x')
        val zipped = zip(a, b, c, d, e)

        assertEquals(Tuple5(1, "two", 3.0, true, 'x'), zipped.value)
    }

    @Test
    fun `zip6 combines six signals into Tuple6`() {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal("two")
        val c = DefaultMutableSignal(3.0)
        val d = DefaultMutableSignal(true)
        val e = DefaultMutableSignal('x')
        val f = DefaultMutableSignal(100L)
        val zipped = zip(a, b, c, d, e, f)

        assertEquals(Tuple6(1, "two", 3.0, true, 'x', 100L), zipped.value)
    }

    @Test
    fun `withLatestFrom combines with latest from other`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }

        assertEquals(110, combined.value)
    }

    @Test
    fun `withLatestFrom only emits when source changes`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal(100)
        val combined = source.withLatestFrom(other) { a, b -> a + b }
        val values = mutableListOf<Int>()

        combined.subscribe { it.onSuccess { v -> values.add(v) } }
        values.clear()

        other.value = 200 // should NOT trigger emission
        assertTrue(values.isEmpty())

        source.value = 20 // should trigger emission with latest from other
        assertEquals(listOf(220), values)
    }

    @Test
    fun `withLatestFrom into pair`() {
        val source = DefaultMutableSignal(10)
        val other = DefaultMutableSignal("hello")
        val combined = source.withLatestFrom(other)

        assertEquals(10 to "hello", combined.value)
    }

    @Test
    fun `combineAll combines multiple signals into list`() {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal(2)
        val c = DefaultMutableSignal(3)
        val combined = combineAll(a, b, c)

        assertEquals(listOf(1, 2, 3), combined.value)
    }

    @Test
    fun `combineAll with empty returns empty list`() {
        val combined = combineAll<Int>()
        assertTrue(combined.value.isEmpty())
    }

    @Test
    fun `combineAll updates when any signal changes`() {
        val a = DefaultMutableSignal(1)
        val b = DefaultMutableSignal(2)
        val combined = combineAll(a, b)

        a.value = 10
        assertEquals(listOf(10, 2), combined.value)
    }
}
