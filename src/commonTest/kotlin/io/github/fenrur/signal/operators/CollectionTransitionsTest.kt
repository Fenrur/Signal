package io.github.fenrur.signal.operators

import io.github.fenrur.signal.*
import kotlin.test.*

class CollectionTransitionsTest {
    @Test fun iterableQueries() {
        val v = OperatorTransitions<Iterable<Int>>(listOf(1, 3, 5), listOf(2, 4, 6, 6))
        v.check("contains(2)", { x -> x.contains(2) }, { x -> x.contains(2) })
        v.check("firstOrNull()", { x -> x.firstOrNull() }, { x -> x.firstOrNull() })
        v.check("lastOrNull()", { x -> x.lastOrNull() }, { x -> x.lastOrNull() })
        v.check("elementAtOrNull(1)", { x -> x.elementAtOrNull(1) }, { x -> x.elementAtOrNull(1) })
        v.check("indexOf(2)", { x -> x.indexOf(2) }, { x -> x.indexOf(2) })
        v.check("lastIndexOf(2)", { x -> x.lastIndexOf(2) }, { x -> x.lastIndexOf(2) })
        v.check("any { it == 2 }", { x -> x.any { it == 2 } }, { x -> x.any { it == 2 } })
        v.check("none { it == 2 }", { x -> x.none { it == 2 } }, { x -> x.none { it == 2 } })
        v.check("firstOrNull { it == 2 }", { x -> x.firstOrNull { it == 2 } }, { x -> x.firstOrNull { it == 2 } })
        v.check("lastOrNull { it == 2 }", { x -> x.lastOrNull { it == 2 } }, { x -> x.lastOrNull { it == 2 } })
        v.check("singleOrNull { it == 2 }", { x -> x.singleOrNull { it == 2 } }, { x -> x.singleOrNull { it == 2 } })
        v.check("find { it == 2 }", { x -> x.find { it == 2 } }, { x -> x.find { it == 2 } })
        v.check("findLast { it == 2 }", { x -> x.findLast { it == 2 } }, { x -> x.findLast { it == 2 } })
        v.check("indexOfFirst { it == 2 }", { x -> x.indexOfFirst { it == 2 } }, { x -> x.indexOfFirst { it == 2 } })
        v.check("indexOfLast { it == 2 }", { x -> x.indexOfLast { it == 2 } }, { x -> x.indexOfLast { it == 2 } })
        v.check("filterNot { it == 2 }", { x -> x.filterNot { it == 2 } }, { x -> x.filterNot { it == 2 } })
        v.check("takeWhile { it == 2 }", { x -> x.takeWhile { it == 2 } }, { x -> x.takeWhile { it == 2 } })
        v.check("dropWhile { it == 2 }", { x -> x.dropWhile { it == 2 } }, { x -> x.dropWhile { it == 2 } })
        v.check("partition { it == 2 }", { x -> x.partition { it == 2 } }, { x -> x.partition { it == 2 } })
    }

    @Test fun iterableTransforms() {
        val v = OperatorTransitions<Iterable<Int>>(listOf(1, 3, 5), listOf(2, 4, 6, 6))
        v.check("mapElements { it * 2 }", { x -> x.mapElements { it * 2 } }, { x -> x.map { it * 2 } })
        v.check("mapNotNullElements { it.takeIf { n -> n == 2 } }", { x -> x.mapNotNullElements { it.takeIf { n -> n == 2 } } }, { x -> x.mapNotNull { it.takeIf { n -> n == 2 } } })
        v.check("flatMapElements { listOf(it, -it) }", { x -> x.flatMapElements { listOf(it, -it) } }, { x -> x.flatMap { listOf(it, -it) } })
        v.check("filterElements { it == 2 }", { x -> x.filterElements { it == 2 } }, { x -> x.filter { it == 2 } })
        v.check("mapIndexed { i, n -> i + n }", { x -> x.mapIndexed { i, n -> i + n } }, { x -> x.mapIndexed { i, n -> i + n } })
        v.check("filterIndexed { i, _ -> i > 0 }", { x -> x.filterIndexed { i, _ -> i > 0 } }, { x -> x.filterIndexed { i, _ -> i > 0 } })
        v.check("distinctBy { it % 2 }", { x -> x.distinctBy { it % 2 } }, { x -> x.distinctBy { it % 2 } })
        v.check("take(2)", { x -> x.take(2) }, { x -> x.take(2) })
        v.check("drop(1)", { x -> x.drop(1) }, { x -> x.drop(1) })
        v.check("distinct()", { x -> x.distinct() }, { x -> x.distinct() })
        v.check("reversed()", { x -> x.reversed() }, { x -> x.reversed() })
        v.check("sorted()", { x -> x.sorted() }, { x -> x.sorted() })
        v.check("sortedDescending()", { x -> x.sortedDescending() }, { x -> x.sortedDescending() })
        v.check("sortedBy { -it }", { x -> x.sortedBy { -it } }, { x -> x.sortedBy { -it } })
        v.check("sortedByDescending { -it }", { x -> x.sortedByDescending { -it } }, { x -> x.sortedByDescending { -it } })
        v.check("sortedWith(reverseOrder())", { x -> x.sortedWith(reverseOrder()) }, { x -> x.sortedWith(reverseOrder()) })
        v.check("chunked(2)", { x -> x.chunked(2) }, { x -> x.chunked(2) })
        v.check("windowed(2)", { x -> x.windowed(2) }, { x -> x.windowed(2) })
        v.check("zipWithNext()", { x -> x.zipWithNext() }, { x -> x.zipWithNext() })
        v.check("zipWithNext { a, b -> a + b }", { x -> x.zipWithNext { a, b -> a + b } }, { x -> x.zipWithNext { a, b -> a + b } })
        v.check("zip(listOf('a', 'b'))", { x -> x.zip(listOf("a", "b")) }, { x -> x.zip(listOf("a", "b")) })
        v.check("associate { it to -it }", { x -> x.associate { it to -it } }, { x -> x.associate { it to -it } })
        v.check("associateWith { -it }", { x -> x.associateWith { -it } }, { x -> x.associateWith { -it } })
        v.check("associateBy({ it % 2 }, { -it })", { x -> x.associateBy({ it % 2 }, { -it }) }, { x -> x.associateBy({ it % 2 }, { -it }) })
        v.check("groupBy({ it % 2 }, { -it })", { x -> x.groupBy({ it % 2 }, { -it }) }, { x -> x.groupBy({ it % 2 }, { -it }) })
        v.check("toList()", { x -> x.toList() }, { x -> x.toList() })
        v.check("toSet()", { x -> x.toSet() }, { x -> x.toSet() })
        v.check("joinToString('|')", { x -> x.joinToString("|") }, { x -> x.joinToString("|") })
    }

    @Test fun iterableAggregates() {
        val v = OperatorTransitions<Iterable<Int>>(listOf(1, 3, 5), listOf(2, 4, 6, 6))
        v.check("minByOrNull { -it }", { x -> x.minByOrNull { -it } }, { x -> x.minByOrNull { -it } })
        v.check("minOfOrNull { -it }", { x -> x.minOfOrNull { -it } }, { x -> x.minOfOrNull { -it } })
        v.check("maxByOrNull { -it }", { x -> x.maxByOrNull { -it } }, { x -> x.maxByOrNull { -it } })
        v.check("maxOfOrNull { -it }", { x -> x.maxOfOrNull { -it } }, { x -> x.maxOfOrNull { -it } })
        v.check("sumOf { it.toLong() }", { x -> x.sumOf { it.toLong() } }, { x -> x.sumOf { it.toLong() } })
        v.check("sumOf { it.toDouble() }", { x -> x.sumOf { it.toDouble() } }, { x -> x.sumOf { it.toDouble() } })
        v.check("sumOf { it.toUInt() }", { x -> x.sumOf { it.toUInt() } }, { x -> x.sumOf { it.toUInt() } })
        v.check("sumOf { it.toULong() }", { x -> x.sumOf { it.toULong() } }, { x -> x.sumOf { it.toULong() } })
    }

    @Test fun nullableElements() {
        val v = OperatorTransitions<Iterable<Int?>>(listOf(null, 2), listOf(3, null))
        v.check("filterNotNullElements()", { x -> x.filterNotNullElements() }, { x -> x.filterNotNull() })
    }

    @Test fun iterablePairs() {
        val v = OperatorTransitions<Iterable<Pair<Int, Int>>>(listOf(1 to 2), listOf(1 to 3, 2 to 4))
        v.check("toMap()", { x -> x.toMap() }, { x -> x.toMap() })
    }

    @Test fun totalsForByte() {
        val v = OperatorTransitions<Iterable<Byte>>(listOf(1.toByte()), listOf(2.toByte(), 4.toByte()))
        v.check("sum()", { x -> x.sum() }, { x -> x.sum() })
        v.check("average()", { x -> x.average() }, { x -> x.average() })
    }

    @Test fun totalsForShort() {
        val v = OperatorTransitions<Iterable<Short>>(listOf(1.toShort()), listOf(2.toShort(), 4.toShort()))
        v.check("sum()", { x -> x.sum() }, { x -> x.sum() })
        v.check("average()", { x -> x.average() }, { x -> x.average() })
    }

    @Test fun totalsForLong() {
        val v = OperatorTransitions<Iterable<Long>>(listOf(1.toLong()), listOf(2.toLong(), 4.toLong()))
        v.check("sum()", { x -> x.sum() }, { x -> x.sum() })
        v.check("average()", { x -> x.average() }, { x -> x.average() })
    }

    @Test fun totalsForFloat() {
        val v = OperatorTransitions<Iterable<Float>>(listOf(1.toFloat()), listOf(2.toFloat(), 4.toFloat()))
        v.check("sum()", { x -> x.sum() }, { x -> x.sum() })
        v.check("average()", { x -> x.average() }, { x -> x.average() })
    }

    @Test fun totalsForDouble() {
        val v = OperatorTransitions<Iterable<Double>>(listOf(1.toDouble()), listOf(2.toDouble(), 4.toDouble()))
        v.check("sum()", { x -> x.sum() }, { x -> x.sum() })
        v.check("average()", { x -> x.average() }, { x -> x.average() })
    }

    @Test fun totalsForUByte() {
        val v = OperatorTransitions<Iterable<UByte>>(listOf(1.toUByte()), listOf(2.toUByte(), 4.toUByte()))
        v.check("sum()", { x -> x.sum() }, { x -> x.sum() })
    }

    @Test fun totalsForUShort() {
        val v = OperatorTransitions<Iterable<UShort>>(listOf(1.toUShort()), listOf(2.toUShort(), 4.toUShort()))
        v.check("sum()", { x -> x.sum() }, { x -> x.sum() })
    }

    @Test fun totalsForUInt() {
        val v = OperatorTransitions<Iterable<UInt>>(listOf(1.toUInt()), listOf(2.toUInt(), 4.toUInt()))
        v.check("sum()", { x -> x.sum() }, { x -> x.sum() })
    }

    @Test fun totalsForULong() {
        val v = OperatorTransitions<Iterable<ULong>>(listOf(1.toULong()), listOf(2.toULong(), 4.toULong()))
        v.check("sum()", { x -> x.sum() }, { x -> x.sum() })
    }

    @Test fun listQueries() {
        val v = OperatorTransitions(listOf(1, 3, 5), listOf(2, 4, 6, 6))
        v.check("firstOrNull()", { x -> x.firstOrNull() }, { x -> x.firstOrNull() })
        v.check("lastOrNull()", { x -> x.lastOrNull() }, { x -> x.lastOrNull() })
        v.check("getOrNull(1)", { x -> x.getOrNull(1) }, { x -> x.getOrNull(1) })
        v.check("contains(2)", { x -> x.contains(2) }, { x -> x.contains(2) })
        v.check("getOrElse(2) { -1 }", { x -> x.getOrElse(2) { -1 } }, { x -> x.getOrElse(2) { -1 } })
        v.check("binarySearch(2)", { x -> x.binarySearch(2) }, { x -> x.binarySearch(2) })
        v.check("slice(0..1)", { x -> x.slice(0..1) }, { x -> x.slice(0..1) })
        v.check("subList(1, 3)", { x -> x.subList(1, 3) }, { x -> x.subList(1, 3) })
        v.check("lastIndex()", { x -> x.lastIndex() }, { x -> x.lastIndex })
        v.check("x[1]", { x -> x[1] }, { x -> x[1] })
    }

    @Test fun listTransforms() {
        val v = OperatorTransitions(listOf(1, 3, 5), listOf(2, 4, 6, 6))
        v.check("filterList { it > 2 }", { x -> x.filterList { it > 2 } }, { x -> x.filter { it > 2 } })
        v.check("mapList { -it }", { x -> x.mapList { -it } }, { x -> x.map { -it } })
        v.check("flatMapList { listOf(it, -it) }", { x -> x.flatMapList { listOf(it, -it) } }, { x -> x.flatMap { listOf(it, -it) } })
        v.check("sorted()", { x -> x.sorted() }, { x -> x.sorted() })
        v.check("sortedDescending()", { x -> x.sortedDescending() }, { x -> x.sortedDescending() })
        v.check("sortedBy { -it }", { x -> x.sortedBy { -it } }, { x -> x.sortedBy { -it } })
        v.check("sortedByDescending { -it }", { x -> x.sortedByDescending { -it } }, { x -> x.sortedByDescending { -it } })
        v.check("sortedWith(reverseOrder())", { x -> x.sortedWith(reverseOrder()) }, { x -> x.sortedWith(reverseOrder()) })
        v.check("reversed()", { x -> x.reversed() }, { x -> x.reversed() })
        v.check("take(2)", { x -> x.take(2) }, { x -> x.take(2) })
        v.check("drop(1)", { x -> x.drop(1) }, { x -> x.drop(1) })
        v.check("distinct()", { x -> x.distinct() }, { x -> x.distinct() })
        v.check("joinToString('|')", { x -> x.joinToString("|") }, { x -> x.joinToString("|") })
        v.check("takeLast(1)", { x -> x.takeLast(1) }, { x -> x.takeLast(1) })
        v.check("dropLast(1)", { x -> x.dropLast(1) }, { x -> x.dropLast(1) })
        v.check("takeLastWhile { it > 4 }", { x -> x.takeLastWhile { it > 4 } }, { x -> x.takeLastWhile { it > 4 } })
        v.check("dropLastWhile { it > 4 }", { x -> x.dropLastWhile { it > 4 } }, { x -> x.dropLastWhile { it > 4 } })
        v.check("x + listOf(7)", { x -> x + listOf(7) }, { x -> x + listOf(7) })
        v.check("x - listOf(3)", { x -> x - listOf(3) }, { x -> x - listOf(3) })
    }

    @Test fun mapQueries() {
        val v = OperatorTransitions(emptyMap<String, Int>(), mapOf("a" to 1, "b" to 2))
        v.check("x['a']", { x -> x["a"] }, { x -> x["a"] })
        v.check("containsKey('a')", { x -> x.containsKey("a") }, { x -> x.containsKey("a") })
        v.check("containsValue(2)", { x -> x.containsValue(2) }, { x -> x.containsValue(2) })
        v.check("getOrDefault('a', -1)", { x -> x.getOrDefault("a", -1) }, { x -> x["a"] ?: -1 })
        v.check("getOrElse('a') { -1 }", { x -> x.getOrElse("a") { -1 } }, { x -> x.getOrElse("a") { -1 } })
        v.check("count()", { x -> x.count() }, { x -> x.count() })
        v.check("any()", { x -> x.any() }, { x -> x.any() })
        v.check("none()", { x -> x.none() }, { x -> x.none() })
        v.check("count { it.value == 1 }", { x -> x.count { it.value == 1 } }, { x -> x.count { it.value == 1 } })
        v.check("any { it.value == 2 }", { x -> x.any { it.value == 2 } }, { x -> x.any { it.value == 2 } })
        v.check("all { it.value == 1 }", { x -> x.all { it.value == 1 } }, { x -> x.all { it.value == 1 } })
        v.check("none { it.key == 'b' }", { x -> x.none { it.key == "b" } }, { x -> x.none { it.key == "b" } })
        v.check("filterKeys { it == 'a' }", { x -> x.filterKeys { it == "a" } }, { x -> x.filterKeys { it == "a" } })
        v.check("filterValues { it == 1 }", { x -> x.filterValues { it == 1 } }, { x -> x.filterValues { it == 1 } })
        v.check("mapKeys { it.key.uppercase() }", { x -> x.mapKeys { it.key.uppercase() } }, { x -> x.mapKeys { it.key.uppercase() } })
        v.check("mapValues { -it.value }", { x -> x.mapValues { -it.value } }, { x -> x.mapValues { -it.value } })
        v.check("filterEntries { it.value == 1 }", { x -> x.filterEntries { it.value == 1 } }, { x -> x.filter { it.value == 1 } })
        v.check("mapEntries { it.value * 2 }", { x -> x.mapEntries { it.value * 2 } }, { x -> x.map { it.value * 2 } })
        v.check("x + mapOf('c' to 7)", { x -> x + mapOf("c" to 7) }, { x -> x + mapOf("c" to 7) })
        v.check("x - 'b'", { x -> x - "b" }, { x -> x - "b" })
    }

    @Test fun setViews() {
        val v = OperatorTransitions(emptySet<Int>(), setOf(1, 2))
        val other = setOf(1, 3)
        v.check("x union other", { x -> x union other }, { x -> x union other })
        v.check("x intersect other", { x -> x intersect other }, { x -> x intersect other })
        v.check("x subtract other", { x -> x subtract other }, { x -> x subtract other })
        v.check("x + other", { x -> x + other }, { x -> x + other })
        v.check("x - other", { x -> x - other }, { x -> x - other })
        v.check("isSubsetOf(other)", { x -> x.isSubsetOf(other) }, { x -> other.containsAll(x) })
        v.check("isDisjoint(other)", { x -> x.isDisjoint(other) }, { x -> x.intersect(other).isEmpty() })
        v.check("symmetricDifference(other)", { x -> x.symmetricDifference(other) }, { x -> (x union other) - (x intersect other) })
        v.check("mapSet { it * 2 }", { x -> x.mapSet { it * 2 } }, { x -> x.map { it * 2 }.toSet() })
    }

    @Test fun collectionViews() {
        val v = OperatorTransitions<Collection<Int>>(listOf(1), listOf(2, 4))
        v.check("contains(2)", { x -> x.contains(2) }, { x -> x.contains(2) })
        v.check("containsAll(listOf(2, 4))", { x -> x.containsAll(listOf(2, 4)) }, { x -> x.containsAll(listOf(2, 4)) })
    }

    @Test fun sequences() {
        val v = OperatorTransitions(sequenceOf(1, 1), sequenceOf(2, 3, 3))
        v.check("count()", { x -> x.count() }, { x -> x.count() })
        v.check("all { it == 1 }", { x -> x.all { it == 1 } }, { x -> x.all { it == 1 } })
        v.check("distinct().toList()", { x -> x.distinct().toList() }, { x -> x.distinct().toList() })
    }

    @Test fun collectionEditsUpdateTheStoredCollection() {
        val values = mutableSignalOf<Collection<Int>>(listOf(1, 2, 1, 3))
        values.removeAll(listOf(1))
        assertEquals(listOf(2, 3), values.value.toList())
        val items = mutableSignalOf<Iterable<Int>>(listOf(1, 2, 1))
        items.remove(1)
        assertEquals(listOf(2, 1), items.value.toList())
        val list = mutableSignalOf(listOf(1, 2, 2, 3, 4))
        list.removeAll(listOf(2))
        assertEquals(listOf(1, 3, 4), list.value)
        list.removeAll { it == 1 }
        assertEquals(listOf(3, 4), list.value)
        list.retainAll(listOf(4))
        assertEquals(listOf(4), list.value)
        val map = mutableSignalOf(mapOf(1 to 2))
        map.putAll(mapOf(1 to 3, 2 to 4))
        assertEquals(mapOf(1 to 3, 2 to 4), map.value)
        map.putIfAbsent(3, 5)
        assertEquals(mapOf(1 to 3, 2 to 4, 3 to 5), map.value)
    }
}
