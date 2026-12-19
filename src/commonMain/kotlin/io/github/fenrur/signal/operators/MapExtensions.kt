@file:JvmName("SignalExtensions")
@file:JvmMultifileClass

package io.github.fenrur.signal.operators

import io.github.fenrur.signal.MutableSignal
import io.github.fenrur.signal.Signal
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/**
 * Puts entry in a map signal.
 */
fun <K, V> MutableSignal<Map<K, V>>.put(key: K, value: V) {
    update { it + (key to value) }
}

/**
 * Removes key from a map signal.
 */
@JvmName("removeFromMap")
fun <K, V> MutableSignal<Map<K, V>>.remove(key: K) {
    update { it - key }
}

/**
 * Clears a map signal.
 */
fun <K, V> MutableSignal<Map<K, V>>.clearMap() {
    value = emptyMap()
}

// Key lookup and views.

@JvmName("sizeMap")
fun <K, V> Signal<Map<K, V>>.size(): Signal<Int> = map { it.size }

@JvmName("isEmptyMap")
fun <K, V> Signal<Map<K, V>>.isEmpty(): Signal<Boolean> = map { it.isEmpty() }

@JvmName("isNotEmptyMap")
fun <K, V> Signal<Map<K, V>>.isNotEmpty(): Signal<Boolean> = map { it.isNotEmpty() }

@JvmName("getMap")
operator fun <K, V> Signal<Map<K, V>>.get(key: K): Signal<V?> = map { it[key] }

@JvmName("getMapSignal")
operator fun <K, V> Signal<Map<K, V>>.get(key: Signal<K>): Signal<V?> =
    combine(this, key) { items, operand -> items[operand] }

@JvmName("containsKeyMap")
fun <K, V> Signal<Map<K, V>>.containsKey(key: K): Signal<Boolean> = map { it.containsKey(key) }

@JvmName("containsKeyMapSignal")
fun <K, V> Signal<Map<K, V>>.containsKey(key: Signal<K>): Signal<Boolean> =
    combine(this, key) { items, operand -> items.containsKey(operand) }

@JvmName("containsValueMap")
fun <K, V> Signal<Map<K, V>>.containsValue(value: V): Signal<Boolean> = map { it.containsValue(value) }

@JvmName("containsValueMapSignal")
fun <K, V> Signal<Map<K, V>>.containsValue(value: Signal<V>): Signal<Boolean> =
    combine(this, value) { items, operand -> items.containsValue(operand) }

@JvmName("keysMap")
fun <K, V> Signal<Map<K, V>>.keys(): Signal<Set<K>> = map { it.keys.toSet() }

@JvmName("valuesMap")
fun <K, V> Signal<Map<K, V>>.values(): Signal<List<V>> = map { it.values.toList() }

@JvmName("entriesMap")
fun <K, V> Signal<Map<K, V>>.entries(): Signal<Set<Map.Entry<K, V>>> = map { it.entries.toSet() }

@JvmName("toListMap")
fun <K, V> Signal<Map<K, V>>.toList(): Signal<List<Pair<K, V>>> = map { it.toList() }

private fun <K, V> Map<K, V>.valueOrDefault(key: K, defaultValue: V): V =
    if (key in this) getValue(key) else defaultValue

/** Returns the default only for an absent key. A mapped null is preserved. */
@JvmName("getOrDefaultMap")
fun <K, V> Signal<Map<K, V>>.getOrDefault(key: K, defaultValue: V): Signal<V> =
    map { entries -> entries.valueOrDefault(key, defaultValue) }

/** Evaluates the default for an absent key or a null value. */
@JvmName("getOrElseMap")
fun <K, V> Signal<Map<K, V>>.getOrElse(key: K, defaultValue: () -> V): Signal<V> =
    map { entries -> entries.getOrElse(key, defaultValue) }

/** Returns the default only for an absent key. A mapped null is preserved. */
@JvmName("getOrDefaultMapSignal")
fun <K, V> Signal<Map<K, V>>.getOrDefault(key: Signal<K>, defaultValue: V): Signal<V> =
    combine(this, key) { entries, k -> entries.valueOrDefault(k, defaultValue) }

/** Evaluates the default for an absent key or a null value. */
@JvmName("getOrElseMapSignal")
fun <K, V> Signal<Map<K, V>>.getOrElse(key: Signal<K>, defaultValue: () -> V): Signal<V> =
    combine(this, key) { entries, k -> entries.getOrElse(k, defaultValue) }

// Queries and transformations over entries.

@JvmName("countMap")
fun <K, V> Signal<Map<K, V>>.count(): Signal<Int> = map { it.count() }

@JvmName("anyMap")
fun <K, V> Signal<Map<K, V>>.any(): Signal<Boolean> = map { it.any() }

@JvmName("noneMap")
fun <K, V> Signal<Map<K, V>>.none(): Signal<Boolean> = map { it.none() }

@JvmName("countMapWhere")
fun <K, V> Signal<Map<K, V>>.count(predicate: (Map.Entry<K, V>) -> Boolean): Signal<Int> =
    map { it.count(predicate) }

@JvmName("anyMapWhere")
fun <K, V> Signal<Map<K, V>>.any(predicate: (Map.Entry<K, V>) -> Boolean): Signal<Boolean> =
    map { it.any(predicate) }

@JvmName("allMapWhere")
fun <K, V> Signal<Map<K, V>>.all(predicate: (Map.Entry<K, V>) -> Boolean): Signal<Boolean> =
    map { it.all(predicate) }

@JvmName("noneMapWhere")
fun <K, V> Signal<Map<K, V>>.none(predicate: (Map.Entry<K, V>) -> Boolean): Signal<Boolean> =
    map { it.none(predicate) }

@JvmName("filterKeysMap")
fun <K, V> Signal<Map<K, V>>.filterKeys(predicate: (K) -> Boolean): Signal<Map<K, V>> =
    map { it.filterKeys(predicate) }

@JvmName("filterValuesMap")
fun <K, V> Signal<Map<K, V>>.filterValues(predicate: (V) -> Boolean): Signal<Map<K, V>> =
    map { it.filterValues(predicate) }

@JvmName("filterEntriesMap")
fun <K, V> Signal<Map<K, V>>.filterEntries(predicate: (Map.Entry<K, V>) -> Boolean): Signal<Map<K, V>> =
    map { it.filter(predicate) }

@JvmName("mapKeysMap")
fun <K, V, R> Signal<Map<K, V>>.mapKeys(transform: (Map.Entry<K, V>) -> R): Signal<Map<R, V>> =
    map { it.mapKeys(transform) }

@JvmName("mapValuesMap")
fun <K, V, R> Signal<Map<K, V>>.mapValues(transform: (Map.Entry<K, V>) -> R): Signal<Map<K, R>> =
    map { it.mapValues(transform) }

@JvmName("mapEntriesMap")
fun <K, V, R> Signal<Map<K, V>>.mapEntries(transform: (Map.Entry<K, V>) -> R): Signal<List<R>> =
    map { it.map(transform) }

@JvmName("plusMap")
operator fun <K, V> Signal<Map<K, V>>.plus(other: Map<K, V>): Signal<Map<K, V>> = map { it.plus(other) }

@JvmName("plusMapSignal")
operator fun <K, V> Signal<Map<K, V>>.plus(other: Signal<Map<K, V>>): Signal<Map<K, V>> =
    combine(this, other) { items, operand -> items.plus(operand) }

@JvmName("minusMap")
operator fun <K, V> Signal<Map<K, V>>.minus(key: K): Signal<Map<K, V>> = map { it.minus(key) }

@JvmName("minusMapSignal")
operator fun <K, V> Signal<Map<K, V>>.minus(key: Signal<K>): Signal<Map<K, V>> =
    combine(this, key) { items, operand -> items.minus(operand) }

// Atomic edits preserve existing snapshots.

@JvmName("setMap")
operator fun <K, V> MutableSignal<Map<K, V>>.set(key: K, value: V) = put(key, value)

@JvmName("putAllMap")
fun <K, V> MutableSignal<Map<K, V>>.putAll(entries: Map<K, V>) {
    update { it + entries }
}

/** Inserts only when the key is absent. A mapped null counts as present. */
@JvmName("putIfAbsentMap")
fun <K, V> MutableSignal<Map<K, V>>.putIfAbsent(key: K, value: V) {
    update { if (key in it) it else it + (key to value) }
}

/** Passes null to the transform if the key is absent. The transform may be retried. */
@JvmName("updateValueMap")
fun <K, V> MutableSignal<Map<K, V>>.updateValue(key: K, transform: (V?) -> V) {
    update { it + (key to transform(it[key])) }
}

@JvmName("removeAllMap")
fun <K, V> MutableSignal<Map<K, V>>.removeAll(keys: Collection<K>) {
    update { it - keys.toSet() }
}

@JvmName("removeAllMapWhere")
fun <K, V> MutableSignal<Map<K, V>>.removeAll(predicate: (Map.Entry<K, V>) -> Boolean) {
    update { it.filterNot(predicate) }
}

@JvmName("replaceAllMap")
fun <K, V> MutableSignal<Map<K, V>>.replaceAll(transform: (Map.Entry<K, V>) -> V) {
    update { it.mapValues(transform) }
}

@JvmName("orEmptyMap")
fun <K, V> Signal<Map<K, V>?>.orEmpty(): Signal<Map<K, V>> = map { it ?: emptyMap() }

@JvmName("clearMapValue")
fun <K, V> MutableSignal<Map<K, V>>.clear() = clearMap()
