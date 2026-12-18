@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Queries shared by List, Set and other repeatable iterables.

@JvmName("containsIterable")
fun <T> Signal<Iterable<T>>.contains(element: T): Signal<Boolean> = map { it.contains(element) }

@JvmName("containsIterableSignal")
fun <T> Signal<Iterable<T>>.contains(element: Signal<T>): Signal<Boolean> =
    combine(this, element) { items, operand -> items.contains(operand) }

@JvmName("countIterable")
fun <T> Signal<Iterable<T>>.count(): Signal<Int> = map { it.count() }

@JvmName("anyIterable")
fun <T> Signal<Iterable<T>>.any(): Signal<Boolean> = map { it.any() }

@JvmName("noneIterable")
fun <T> Signal<Iterable<T>>.none(): Signal<Boolean> = map { it.none() }

@JvmName("countIterableWhere")
fun <T> Signal<Iterable<T>>.count(predicate: (T) -> Boolean): Signal<Int> = map { it.count(predicate) }

@JvmName("allIterableWhere")
fun <T> Signal<Iterable<T>>.all(predicate: (T) -> Boolean): Signal<Boolean> = map { it.all(predicate) }

@JvmName("anyIterableWhere")
fun <T> Signal<Iterable<T>>.any(predicate: (T) -> Boolean): Signal<Boolean> = map { it.any(predicate) }

@JvmName("noneIterableWhere")
fun <T> Signal<Iterable<T>>.none(predicate: (T) -> Boolean): Signal<Boolean> = map { it.none(predicate) }

@JvmName("firstOrNullIterableWhere")
fun <T> Signal<Iterable<T>>.firstOrNull(predicate: (T) -> Boolean): Signal<T?> =
    map { it.firstOrNull(predicate) }

@JvmName("lastOrNullIterableWhere")
fun <T> Signal<Iterable<T>>.lastOrNull(predicate: (T) -> Boolean): Signal<T?> =
    map { it.lastOrNull(predicate) }

@JvmName("singleOrNullIterableWhere")
fun <T> Signal<Iterable<T>>.singleOrNull(predicate: (T) -> Boolean): Signal<T?> =
    map { it.singleOrNull(predicate) }

@JvmName("findIterableWhere")
fun <T> Signal<Iterable<T>>.find(predicate: (T) -> Boolean): Signal<T?> = map { it.find(predicate) }

@JvmName("findLastIterableWhere")
fun <T> Signal<Iterable<T>>.findLast(predicate: (T) -> Boolean): Signal<T?> =
    map { it.findLast(predicate) }

@JvmName("indexOfFirstIterableWhere")
fun <T> Signal<Iterable<T>>.indexOfFirst(predicate: (T) -> Boolean): Signal<Int> =
    map { it.indexOfFirst(predicate) }

@JvmName("indexOfLastIterableWhere")
fun <T> Signal<Iterable<T>>.indexOfLast(predicate: (T) -> Boolean): Signal<Int> =
    map { it.indexOfLast(predicate) }

@JvmName("firstOrNullIterable")
fun <T> Signal<Iterable<T>>.firstOrNull(): Signal<T?> = map { it.firstOrNull() }

@JvmName("lastOrNullIterable")
fun <T> Signal<Iterable<T>>.lastOrNull(): Signal<T?> = map { it.lastOrNull() }

@JvmName("singleOrNullIterable")
fun <T> Signal<Iterable<T>>.singleOrNull(): Signal<T?> = map { it.singleOrNull() }

@JvmName("elementAtOrNullIterable")
fun <T> Signal<Iterable<T>>.elementAtOrNull(index: Int): Signal<T?> = map { it.elementAtOrNull(index) }

@JvmName("elementAtOrNullIterableSignal")
fun <T> Signal<Iterable<T>>.elementAtOrNull(index: Signal<Int>): Signal<T?> =
    combine(this, index) { items, operand -> items.elementAtOrNull(operand) }

@JvmName("indexOfIterable")
fun <T> Signal<Iterable<T>>.indexOf(element: T): Signal<Int> = map { it.indexOf(element) }

@JvmName("indexOfIterableSignal")
fun <T> Signal<Iterable<T>>.indexOf(element: Signal<T>): Signal<Int> =
    combine(this, element) { items, operand -> items.indexOf(operand) }

@JvmName("lastIndexOfIterable")
fun <T> Signal<Iterable<T>>.lastIndexOf(element: T): Signal<Int> = map { it.lastIndexOf(element) }

@JvmName("lastIndexOfIterableSignal")
fun <T> Signal<Iterable<T>>.lastIndexOf(element: Signal<T>): Signal<Int> =
    combine(this, element) { items, operand -> items.lastIndexOf(operand) }

// Element-level transformations avoid shadowing whole-signal map and filter.

@JvmName("mapElementsIterable")
fun <T, R> Signal<Iterable<T>>.mapElements(transform: (T) -> R): Signal<List<R>> =
    map { it.map(transform) }

@JvmName("mapNotNullElementsIterable")
fun <T, R : Any> Signal<Iterable<T>>.mapNotNullElements(transform: (T) -> R?): Signal<List<R>> =
    map { it.mapNotNull(transform) }

@JvmName("flatMapElementsIterable")
fun <T, R> Signal<Iterable<T>>.flatMapElements(transform: (T) -> Iterable<R>): Signal<List<R>> =
    map { it.flatMap(transform) }

@JvmName("filterElementsIterable")
fun <T> Signal<Iterable<T>>.filterElements(predicate: (T) -> Boolean): Signal<List<T>> =
    map { it.filter(predicate) }

@JvmName("filterNotNullElementsIterable")
fun <T : Any> Signal<Iterable<T?>>.filterNotNullElements(): Signal<List<T>> = map { it.filterNotNull() }

@JvmName("filterNotIterable")
fun <T> Signal<Iterable<T>>.filterNot(predicate: (T) -> Boolean): Signal<List<T>> =
    map { it.filterNot(predicate) }

@JvmName("mapIndexedIterable")
fun <T, R> Signal<Iterable<T>>.mapIndexed(transform: (Int, T) -> R): Signal<List<R>> =
    map { it.mapIndexed(transform) }

@JvmName("filterIndexedIterable")
fun <T> Signal<Iterable<T>>.filterIndexed(predicate: (Int, T) -> Boolean): Signal<List<T>> =
    map { it.filterIndexed(predicate) }

@JvmName("partitionIterable")
fun <T> Signal<Iterable<T>>.partition(predicate: (T) -> Boolean): Signal<Pair<List<T>, List<T>>> =
    map { it.partition(predicate) }

@JvmName("distinctByIterable")
fun <T, K> Signal<Iterable<T>>.distinctBy(selector: (T) -> K): Signal<List<T>> =
    map { it.distinctBy(selector) }

@JvmName("takeWhileIterable")
fun <T> Signal<Iterable<T>>.takeWhile(predicate: (T) -> Boolean): Signal<List<T>> =
    map { it.takeWhile(predicate) }

@JvmName("dropWhileIterable")
fun <T> Signal<Iterable<T>>.dropWhile(predicate: (T) -> Boolean): Signal<List<T>> =
    map { it.dropWhile(predicate) }

@JvmName("takeIterable")
fun <T> Signal<Iterable<T>>.take(n: Int): Signal<List<T>> = map { it.take(n) }

@JvmName("dropIterable")
fun <T> Signal<Iterable<T>>.drop(n: Int): Signal<List<T>> = map { it.drop(n) }

@JvmName("distinctIterable")
fun <T> Signal<Iterable<T>>.distinct(): Signal<List<T>> = map { it.distinct() }

@JvmName("reversedIterable")
fun <T> Signal<Iterable<T>>.reversed(): Signal<List<T>> = map { it.reversed() }

@JvmName("sortedIterable")
fun <T : Comparable<T>> Signal<Iterable<T>>.sorted(): Signal<List<T>> = map { it.sorted() }

@JvmName("sortedDescendingIterable")
fun <T : Comparable<T>> Signal<Iterable<T>>.sortedDescending(): Signal<List<T>> =
    map { it.sortedDescending() }

@JvmName("sortedByIterable")
fun <T, R : Comparable<R>> Signal<Iterable<T>>.sortedBy(selector: (T) -> R?): Signal<List<T>> =
    map { it.sortedBy(selector) }

@JvmName("sortedByDescendingIterable")
fun <T, R : Comparable<R>> Signal<Iterable<T>>.sortedByDescending(selector: (T) -> R?): Signal<List<T>> =
    map { it.sortedByDescending(selector) }

@JvmName("sortedWithIterable")
fun <T> Signal<Iterable<T>>.sortedWith(comparator: Comparator<in T>): Signal<List<T>> =
    map { it.sortedWith(comparator) }

@JvmName("chunkedIterable")
fun <T> Signal<Iterable<T>>.chunked(size: Int): Signal<List<List<T>>> = map { it.chunked(size) }

@JvmName("windowedIterable")
fun <T> Signal<Iterable<T>>.windowed(size: Int, step: Int = 1, partialWindows: Boolean = false): Signal<List<List<T>>> =
    map { it.windowed(size, step, partialWindows) }

@JvmName("zipWithNextIterable")
fun <T> Signal<Iterable<T>>.zipWithNext(): Signal<List<Pair<T, T>>> = map { it.zipWithNext() }

@JvmName("zipWithNextIterableTransform")
fun <T, R> Signal<Iterable<T>>.zipWithNext(transform: (T, T) -> R): Signal<List<R>> =
    map { it.zipWithNext(transform) }

@JvmName("zipIterable")
fun <T, R> Signal<Iterable<T>>.zip(other: Iterable<R>): Signal<List<Pair<T, R>>> = map { it.zip(other) }

@JvmName("zipIterableSignal")
fun <T, R> Signal<Iterable<T>>.zip(other: Signal<Iterable<R>>): Signal<List<Pair<T, R>>> =
    combine(this, other) { items, operand -> items.zip(operand) }

// Grouping, indexing and conversion.

@JvmName("associateIterable")
fun <T, K, V> Signal<Iterable<T>>.associate(transform: (T) -> Pair<K, V>): Signal<Map<K, V>> =
    map { it.associate(transform) }

@JvmName("associateWithIterable")
fun <T, V> Signal<Iterable<T>>.associateWith(valueSelector: (T) -> V): Signal<Map<T, V>> =
    map { it.associateWith(valueSelector) }

@JvmName("associateByIterable")
fun <T, K> Signal<Iterable<T>>.associateBy(keySelector: (T) -> K): Signal<Map<K, T>> =
    map { it.associateBy(keySelector) }

@JvmName("associateByIterableTransform")
fun <T, K, V> Signal<Iterable<T>>.associateBy(keySelector: (T) -> K, valueTransform: (T) -> V): Signal<Map<K, V>> =
    map { it.associateBy(keySelector, valueTransform) }

@JvmName("groupByIterable")
fun <T, K> Signal<Iterable<T>>.groupBy(keySelector: (T) -> K): Signal<Map<K, List<T>>> =
    map { it.groupBy(keySelector) }

@JvmName("groupByIterableTransform")
fun <T, K, V> Signal<Iterable<T>>.groupBy(keySelector: (T) -> K, valueTransform: (T) -> V): Signal<Map<K, List<V>>> =
    map { it.groupBy(keySelector, valueTransform) }

@JvmName("toListIterable")
fun <T> Signal<Iterable<T>>.toList(): Signal<List<T>> = map { it.toList() }

@JvmName("toSetIterable")
fun <T> Signal<Iterable<T>>.toSet(): Signal<Set<T>> = map { it.toSet() }

@JvmName("toMapIterable")
fun <K, V> Signal<Iterable<Pair<K, V>>>.toMap(): Signal<Map<K, V>> = map { it.toMap() }

@JvmName("joinToStringIterable")
fun <T> Signal<Iterable<T>>.joinToString(
    separator: String = ", ",
    prefix: String = "",
    postfix: String = ""
): Signal<String> = map { it.joinToString(separator, prefix, postfix) }

// Aggregations run on a single snapshot. Empty inputs follow Kotlin collection semantics.

@JvmName("foldIterable")
fun <T, R> Signal<Iterable<T>>.fold(initial: R, operation: (R, T) -> R): Signal<R> =
    map { it.fold(initial, operation) }

@JvmName("reduceOrNullIterable")
fun <T> Signal<Iterable<T>>.reduceOrNull(operation: (T, T) -> T): Signal<T?> =
    map { it.reduceOrNull(operation) }

// The generic Comparable overload orders NaN last. Kotlin's Float and Double
// minima propagate it. Keep one public signature and evaluate each selector once.
private inline fun <T, R : Comparable<R>> Iterable<T>.minimumOrNull(selector: (T) -> R): R? {
    val items = iterator()
    if (!items.hasNext()) return null
    var minimum = selector(items.next())
    while (items.hasNext()) {
        val next = selector(items.next())
        if (!minimum.isFloatingNaN() && (next.isFloatingNaN() || minimum > next)) minimum = next
    }
    return minimum
}

private fun Any.isFloatingNaN() = this is Double && isNaN() || this is Float && isNaN()

@JvmName("minOrNullIterable")
fun <T : Comparable<T>> Signal<Iterable<T>>.minOrNull(): Signal<T?> = map { it.minimumOrNull { item -> item } }

@JvmName("minByOrNullIterable")
fun <T, R : Comparable<R>> Signal<Iterable<T>>.minByOrNull(selector: (T) -> R): Signal<T?> =
    map { it.minByOrNull(selector) }

@JvmName("minOfOrNullIterable")
fun <T, R : Comparable<R>> Signal<Iterable<T>>.minOfOrNull(selector: (T) -> R): Signal<R?> =
    map { it.minimumOrNull(selector) }

@JvmName("maxOrNullIterable")
fun <T : Comparable<T>> Signal<Iterable<T>>.maxOrNull(): Signal<T?> = map { it.maxOrNull() }

@JvmName("maxByOrNullIterable")
fun <T, R : Comparable<R>> Signal<Iterable<T>>.maxByOrNull(selector: (T) -> R): Signal<T?> =
    map { it.maxByOrNull(selector) }

@JvmName("maxOfOrNullIterable")
fun <T, R : Comparable<R>> Signal<Iterable<T>>.maxOfOrNull(selector: (T) -> R): Signal<R?> =
    map { it.maxOfOrNull(selector) }

@JvmName("sumIterableByte")
fun Signal<Iterable<Byte>>.sum(): Signal<Int> = map { it.sum() }

@JvmName("averageIterableByte")
fun Signal<Iterable<Byte>>.average(): Signal<Double> = map { it.average() }

@JvmName("sumIterableShort")
fun Signal<Iterable<Short>>.sum(): Signal<Int> = map { it.sum() }

@JvmName("averageIterableShort")
fun Signal<Iterable<Short>>.average(): Signal<Double> = map { it.average() }

@JvmName("sumIterableInt")
fun Signal<Iterable<Int>>.sum(): Signal<Int> = map { it.sum() }

@JvmName("averageIterableInt")
fun Signal<Iterable<Int>>.average(): Signal<Double> = map { it.average() }

@JvmName("sumIterableLong")
fun Signal<Iterable<Long>>.sum(): Signal<Long> = map { it.sum() }

@JvmName("averageIterableLong")
fun Signal<Iterable<Long>>.average(): Signal<Double> = map { it.average() }

@JvmName("sumIterableFloat")
fun Signal<Iterable<Float>>.sum(): Signal<Float> = map { it.sum() }

@JvmName("averageIterableFloat")
fun Signal<Iterable<Float>>.average(): Signal<Double> = map { it.average() }

@JvmName("sumIterableDouble")
fun Signal<Iterable<Double>>.sum(): Signal<Double> = map { it.sum() }

@JvmName("averageIterableDouble")
fun Signal<Iterable<Double>>.average(): Signal<Double> = map { it.average() }

@JvmName("sumIterableUByte")
fun Signal<Iterable<UByte>>.sum(): Signal<UInt> = map { it.sum() }

@JvmName("sumIterableUShort")
fun Signal<Iterable<UShort>>.sum(): Signal<UInt> = map { it.sum() }

@JvmName("sumIterableUInt")
fun Signal<Iterable<UInt>>.sum(): Signal<UInt> = map { it.sum() }

@JvmName("sumIterableULong")
fun Signal<Iterable<ULong>>.sum(): Signal<ULong> = map { it.sum() }

@OptIn(kotlin.experimental.ExperimentalTypeInference::class)
@OverloadResolutionByLambdaReturnType
@JvmName("sumOfIterableInt")
fun <T> Signal<Iterable<T>>.sumOf(selector: (T) -> Int): Signal<Int> = map { it.sumOf(selector) }

@OptIn(kotlin.experimental.ExperimentalTypeInference::class)
@OverloadResolutionByLambdaReturnType
@JvmName("sumOfIterableLong")
fun <T> Signal<Iterable<T>>.sumOf(selector: (T) -> Long): Signal<Long> = map { it.sumOf(selector) }

@OptIn(kotlin.experimental.ExperimentalTypeInference::class)
@OverloadResolutionByLambdaReturnType
@JvmName("sumOfIterableDouble")
fun <T> Signal<Iterable<T>>.sumOf(selector: (T) -> Double): Signal<Double> = map { it.sumOf(selector) }

@OptIn(kotlin.experimental.ExperimentalTypeInference::class)
@OverloadResolutionByLambdaReturnType
@JvmName("sumOfIterableUInt")
fun <T> Signal<Iterable<T>>.sumOf(selector: (T) -> UInt): Signal<UInt> = map { it.sumOf(selector) }

@OptIn(kotlin.experimental.ExperimentalTypeInference::class)
@OverloadResolutionByLambdaReturnType
@JvmName("sumOfIterableULong")
fun <T> Signal<Iterable<T>>.sumOf(selector: (T) -> ULong): Signal<ULong> = map { it.sumOf(selector) }

// Updates on a signal declared as MutableSignal<Iterable<T>> publish a new list.

@JvmName("addIterable")
fun <T> MutableSignal<Iterable<T>>.add(element: T) {
    update { it + element }
}

@JvmName("addAllIterable")
fun <T> MutableSignal<Iterable<T>>.addAll(elements: Iterable<T>) {
    update { it + elements }
}

@JvmName("removeIterable")
fun <T> MutableSignal<Iterable<T>>.remove(element: T) {
    update { it - element }
}

@JvmName("removeAllIterableWhere")
fun <T> MutableSignal<Iterable<T>>.removeAll(predicate: (T) -> Boolean) {
    update { it.filterNot(predicate) }
}

@JvmName("replaceAllIterable")
fun <T> MutableSignal<Iterable<T>>.replaceAll(transform: (T) -> T) {
    update { it.map(transform) }
}

fun <T> MutableSignal<Iterable<T>>.clearIterable() {
    value = emptyList()
}

@JvmName("orEmptyIterable")
fun <T> Signal<Iterable<T>?>.orEmpty(): Signal<Iterable<T>> = map { it ?: emptyList() }

@JvmName("clearIterableValue")
fun <T> MutableSignal<Iterable<T>>.clear() = clearIterable()
