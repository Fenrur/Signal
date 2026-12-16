package io.github.fenrur.signal.operators

import io.github.fenrur.signal.mutableSignalOf
import kotlin.test.*

class MutableSignalExtensionsTest {

    @Test
    fun `bimap reads with forward transform`() {
        val source = mutableSignalOf("42")
        val mapped = source.bimap(
            forward = { it.toInt() },
            reverse = { it.toString() }
        )

        assertEquals(42, mapped.value)
    }

    @Test
    fun `bimap writes with reverse transform`() {
        val source = mutableSignalOf("42")
        val mapped = source.bimap(
            forward = { it.toInt() },
            reverse = { it.toString() }
        )

        mapped.value = 100
        assertEquals("100", source.value)
        assertEquals(100, mapped.value)
    }

    @Test
    fun `bimap update applies both transforms`() {
        val source = mutableSignalOf("10")
        val mapped = source.bimap(
            forward = { it.toInt() },
            reverse = { it.toString() }
        )

        mapped.update { it + 5 }
        assertEquals("15", source.value)
        assertEquals(15, mapped.value)
    }

    @Test
    fun `bimap notifies subscribers on source change`() {
        val source = mutableSignalOf("1")
        val mapped = source.bimap(
            forward = { it.toInt() },
            reverse = { it.toString() }
        )
        val values = mutableListOf<Int>()

        mapped.subscribe { it.onSuccess { v -> values.add(v) } }

        source.value = "2"
        source.value = "3"

        assertEquals(listOf(1, 2, 3), values)
    }

    @Test
    fun `bimap notifies subscribers on mapped write`() {
        val source = mutableSignalOf("1")
        val mapped = source.bimap(
            forward = { it.toInt() },
            reverse = { it.toString() }
        )
        val values = mutableListOf<Int>()

        mapped.subscribe { it.onSuccess { v -> values.add(v) } }

        mapped.value = 10
        mapped.value = 20

        assertEquals(listOf(1, 10, 20), values)
    }

    @Test
    fun `bimap close stops notifications`() {
        val source = mutableSignalOf("1")
        val mapped = source.bimap(
            forward = { it.toInt() },
            reverse = { it.toString() }
        )
        val values = mutableListOf<Int>()

        mapped.subscribe { it.onSuccess { v -> values.add(v) } }
        mapped.close()

        source.value = "99"

        assertTrue(mapped.isClosed)
        assertEquals(listOf(1), values) // Only initial value
    }

    @Test
    fun `bimap write on closed signal does nothing`() {
        val source = mutableSignalOf("1")
        val mapped = source.bimap(
            forward = { it.toInt() },
            reverse = { it.toString() }
        )

        mapped.close()
        mapped.value = 99

        assertEquals("1", source.value)
    }

    @Test
    fun `bimap update on closed signal does nothing`() {
        val source = mutableSignalOf("1")
        val mapped = source.bimap(
            forward = { it.toInt() },
            reverse = { it.toString() }
        )

        mapped.close()
        mapped.update { it + 100 }

        assertEquals("1", source.value)
    }

    @Test
    fun `bimap can be used as property delegate`() {
        val source = mutableSignalOf("5")
        val mapped = source.bimap(
            forward = { it.toInt() },
            reverse = { it.toString() }
        )

        var prop by mapped
        assertEquals(5, prop)

        prop = 42
        assertEquals("42", source.value)
    }

    @Test
    fun `bimap chaining works`() {
        val source = mutableSignalOf(10)
        val doubled = source.bimap(
            forward = { it * 2 },
            reverse = { it / 2 }
        )
        val asString = doubled.bimap(
            forward = { it.toString() },
            reverse = { it.toInt() }
        )

        assertEquals("20", asString.value)

        asString.value = "100"
        assertEquals(100, doubled.value)
        assertEquals(50, source.value)
    }

    @Test
    fun `bimap with identity transforms is pass-through`() {
        val source = mutableSignalOf(42)
        val identity = source.bimap(
            forward = { it },
            reverse = { it }
        )

        assertEquals(42, identity.value)
        identity.value = 100
        assertEquals(100, source.value)
    }

    @Test
    fun `conditional updates preserve values when the condition fails`() {
        val x = mutableSignalOf<Int?>(null)
        val events = mutableListOf<Int?>()
        val cancel = x.subscribe { events.add(it.getOrThrow()) }
        x.setIfNull(2)
        x.setIfNull(3)
        x.updateIf({ it == 2 }) { 5 }
        x.updateIf({ it == 2 }) { error("predicate is false") }
        cancel()
        assertEquals(listOf(null, 2, 5), events)
    }
}
