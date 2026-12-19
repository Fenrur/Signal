package io.github.fenrur.signal.operators

import io.github.fenrur.signal.*
import kotlin.test.*

class ValueOperatorsTest {
    @Test fun listAccessDistinguishesFailedAndMissingPositions() {
        val list = mutableSignalOf(listOf("a", "b"))
        val index = mutableSignalOf(0)
        val strict = list[index]
        val optional = list.getOrNull(index)
        val seen = mutableListOf<Result<String>>()
        val stop = strict.subscribe { seen.add(it) }
        index.value = -1
        assertNull(optional.value)
        assertFailsWith<IndexOutOfBoundsException> { strict.value }
        batch {
            list.value = listOf("b", "a")
            index.value = 1
        }
        stop()
        assertEquals(listOf("a", null, "a"), seen.map { it.getOrNull() })
        assertIs<IndexOutOfBoundsException>(seen[1].exceptionOrNull())
    }

    @Test fun mapDistinguishesNullFromAbsentKey() {
        val map = mutableSignalOf(mapOf("x" to null, "y" to 4))
        val selected = mutableSignalOf("x")
        val item = zip(map.containsKey(selected), map.getOrDefault(selected, -1), map.getOrElse(selected) { -1 })
        val seen = mutableListOf<Triple<Boolean, Int?, Int?>>()
        val stop = item.subscribe { seen.add(it.getOrThrow()) }
        map.putIfAbsent("x", 5)
        selected.value = "z"
        batch {
            map["z"] = 3
            selected.value = "y"
        }
        stop()
        assertEquals(listOf<Triple<Boolean, Int?, Int?>>(Triple(true, null, -1), Triple(false, -1, -1), Triple(true, 4, 4)), seen)
    }

    @Test fun changingSetsAndDuplicateCollectionEntries() {
        val xs = mutableSignalOf<Collection<Int>>(listOf(1, 1, 2))
        val required = mutableSignalOf<Collection<Int>>(setOf(1, 2))
        val included = xs.containsAll(required)
        val seen = mutableListOf<Boolean>()
        val cancel = included.subscribe { seen.add(it.getOrThrow()) }
        xs.remove(1)
        assertEquals(listOf(1, 2), xs.value.toList())
        xs.remove(1)
        required.clear()
        cancel()
        assertEquals(listOf(true, false, true), seen)
        val sets = listOf(emptySet(), setOf(1, 2), setOf(2, 3), setOf(1))
        verifySeries(sets, { it.symmetricDifference(signalOf(setOf(1, 2))) },
            { (it union setOf(1, 2)) - (it intersect setOf(1, 2)) })
    }

    @Test fun floatingAggregatesWithEmptyAndSpecialInputs() {
        val rows = listOf(emptyList(), listOf(0.0, -0.0), listOf(2.0, Double.NaN), listOf(3.0, 4.0))
        verifySeries(rows, { it.minOrNull() }, { it.minOrNull() })
        verifySeries(rows, { it.maxOfOrNull { x -> x } }, { it.maxOfOrNull { x -> x } })
        verifySeries(rows, { it.average() }, { it.average() })
    }

    @Test fun boundedSequenceCanBeReadAgain() {
        val seq = listOf(emptySequence(), sequenceOf(1, 1, 2), generateSequence(1) { it + 1 })
        verifySeries(seq, { it.take(5).distinct().filterElements { x -> x % 2 == 1 }.toList() },
            { it.take(5).distinct().filter { x -> x % 2 == 1 }.toList() })
    }

    @Test fun unicodeAndEmptyText() {
        val texts = listOf("", " ", "ß", "été", "a:b::")
        verifySeries(texts, { it.uppercase() }, { it.uppercase() })
        verifySeries(texts, { it.split(":") }, { it.split(":") })
        verifySeries(texts, { it.getOrNull(signalOf(1)) }, { it.getOrNull(1) })
        verifySeries(texts, { it.lastIndexOf("") }, { it.lastIndexOf("") })
        verifySeries(listOf('ß', 'λ', '1', 'A'), { it.digitToIntOrNull(16) }, { it.digitToIntOrNull(16) })
        verifySeries(listOf(Regex("a"), Regex(""), Regex("z")), { it.findAllText("abc") },
            { it.findAll("abc").map { m -> m.value }.toList() })
    }

    @Test fun pairsAndTriplesIgnoreUpdatesToOtherComponents() {
        verifySeries(listOf(1 to "a", 1 to "b", 2 to "b"), { it.component1() }, { it.first })
        val rows = listOf(Triple(0, 0, 0), Triple(1, 1, 0), Triple(0, 1, 1))
        verifySeries(rows, { it.mapThird { x -> x + 1 }.component3() }, { it.third + 1 })
    }

    @Test fun resultDistinguishesNullableSuccessAndFailure() {
        val failure = IllegalArgumentException("malformed")
        val rows = listOf(Result.success(1), Result.success(null), Result.failure<Int?>(failure), Result.success(1))
        verifySeries(rows, { it.getOrDefault(3) }, { it.getOrDefault(3) })
        verifySeries(rows, { it.recover { 3 } }, { it.recover { 3 } })
        verifySeries(rows, { it.exceptionOrNull() }, { it.exceptionOrNull() })
    }

    @Test fun conditionalViewDoesNotReadInactiveBranch() {
        val enabled = mutableSignalOf(true)
        val divisor = mutableSignalOf(2)
        val active = enabled.ifElse(signalOf(6) / divisor, 0)
        val seen = mutableListOf<Result<Int>>()
        val cancel = active.subscribe { seen.add(it) }
        batch { enabled.toggle(); divisor.value = 0 }
        assertEquals(0, active.value)
        batch { divisor.value = 3; enabled.toggle() }
        cancel()
        assertEquals(listOf(3, 0, 2), seen.map { it.getOrThrow() })
    }

    @Test fun mappedWriteAndNullableFallbackCanShareABatch() {
        val raw = mutableSignalOf("001")
        val view = raw.bimap(String::toInt, Int::toString)
        val overridePrice = mutableSignalOf<Int?>(null)
        val price = overridePrice.orDefault(view)
        val seen = mutableListOf<Int>()
        val cancel = price.subscribe { seen.add(it.getOrThrow()) }
        view.updateIf({ it > 1 }) { 5 }
        assertEquals("001", raw.value)
        batch { overridePrice.setIfNull(4); view.value = 2 }
        overridePrice.value = null
        cancel()
        assertEquals(listOf(1, 4, 2), seen)
    }
}
