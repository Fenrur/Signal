# Signal operators by type

Select a type to see its declarations. Each test link opens runnable examples for that family. The common operators use the same package on every platform. Java types are available only on the JVM.

```kotlin
import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*

fun main() {
    val cart = mutableSignalOf(listOf("tea", "coffee", "tea"))
    val prices = mutableSignalOf(mapOf("tea" to 3, "coffee" to 5))
    val offers = mutableSignalOf(setOf("tea", "milk"))

    val products = cart.toSet()
    val eligible = products intersect offers
    val selected = mutableSignalOf("coffee")
    val price = prices[selected]

    check(eligible.value == setOf("tea"))
    check(price.value == 5)
    batch {
        prices["tea"] = 4
        selected.value = "tea"
        cart.add("milk")
    }
    check(price.value == 4)
    check(eligible.value == setOf("tea", "milk"))
}
```

## Choosing an operator

- Use `map` and `filter` on the signal itself. Use `mapElements` and `filterElements` on its contents. `mapList`, `mapSet` and `mapValues` give collection-specific results.
- A plain operand is fixed. A signal operand is observed. For example, `items.getOrNull(index)` follows the index as well as the list when `index` is a `Signal<Int>`.
- `enabled.ifElse(quantity, 0)` observes the quantity only when enabled. Either branch can be a fixed value. To return a signal object as data, use `enabled.map { if (it) quantity else null }`.
- To search a collection of signals for the signal object itself, specify the element type, as in `items.contains<Signal<Int>>(quantity)` or `items.indexOf<Signal<Int>>(quantity)`.
- Declare writable collections as `MutableSignal<List<T>>`, `MutableSignal<Set<T>>` or `MutableSignal<Map<K, V>>`. Edits replace the collection. For arrays, `items[i] = value` copies on change. In-place changes through `items.value` bypass notification.
- Strict indexed reads and edits, including `removeAt`, throw for invalid positions. Use `getOrNull` when a position can be missing. A map lookup returns a nullable signal. Use `containsKey` to distinguish a missing key from a stored null.
- Use repeatable sequences for reactive queries. Limit infinite sequences with `take` before collecting. Apply `batch` to coalesce multiple writes.

## Testing a new overload

Keep the same view subscribed while updating each input. Check notifications before reading `.value`, then change the input back and check cancellation. The [shared test helper](src/commonTest/kotlin/io/github/fenrur/signal/operators/OperatorTransitions.kt) and [collection tests](src/commonTest/kotlin/io/github/fenrur/signal/operators/CollectionTransitionsTest.kt) demonstrate this pattern. For Java types, see the [JVM transition tests](src/jvmTest/kotlin/io/github/fenrur/signal/operators/RetainedJavaOperatorsTest.kt).

Run `./gradlew jvmTest checkOperatorCatalogue` to include the [batch and subscription tests](src/commonTest/kotlin/io/github/fenrur/signal/audit) as well as the per-family tests below.

## Collections and sequences

`List` and `Set` also support the queries on `Collection` and `Iterable`. For example, `cart.size()` uses the list overload, while `cart.groupBy { it.length }` is shared by iterables.

| Family | Signatures | Tests |
|---|---:|---:|
| [`List`](src/commonMain/kotlin/io/github/fenrur/signal/operators/ListExtensions.kt) | 69 | [43](src/commonTest/kotlin/io/github/fenrur/signal/operators/ListExtensionsTest.kt) |
| [`Set`](src/commonMain/kotlin/io/github/fenrur/signal/operators/SetExtensions.kt) | 29 | [8](src/commonTest/kotlin/io/github/fenrur/signal/operators/SetExtensionsTest.kt) |
| [`Map`](src/commonMain/kotlin/io/github/fenrur/signal/operators/MapExtensions.kt) | 46 | [11](src/commonTest/kotlin/io/github/fenrur/signal/operators/MapExtensionsTest.kt) |
| [`Collection`](src/commonMain/kotlin/io/github/fenrur/signal/operators/CollectionExtensions.kt) | 17 | [5](src/commonTest/kotlin/io/github/fenrur/signal/operators/CollectionExtensionsTest.kt) |
| [`Iterable`](src/commonMain/kotlin/io/github/fenrur/signal/operators/IterableExtensions.kt) | 99 | [16](src/commonTest/kotlin/io/github/fenrur/signal/operators/IterableExtensionsTest.kt) |
| [`Sequence`](src/commonMain/kotlin/io/github/fenrur/signal/operators/SequenceExtensions.kt) | 15 | [3](src/commonTest/kotlin/io/github/fenrur/signal/operators/SequenceExtensionsTest.kt) |

## Text

Use `CharSequence` for shared searches, including `startsWith`, `contains` and `matches`. String-specific operations include parsing, splitting and replacement.

| Family | Signatures | Tests |
|---|---:|---:|
| [`String`](src/commonMain/kotlin/io/github/fenrur/signal/operators/StringExtensions.kt) | 45 | [16](src/commonTest/kotlin/io/github/fenrur/signal/operators/StringExtensionsTest.kt) |
| [`CharSequence`](src/commonMain/kotlin/io/github/fenrur/signal/operators/CharSequenceExtensions.kt) | 20 | [3](src/commonTest/kotlin/io/github/fenrur/signal/operators/CharSequenceExtensionsTest.kt) |
| [`Char`](src/commonMain/kotlin/io/github/fenrur/signal/operators/CharExtensions.kt) | 10 | [1](src/commonTest/kotlin/io/github/fenrur/signal/operators/CharExtensionsTest.kt) |
| [`Regex`](src/commonMain/kotlin/io/github/fenrur/signal/operators/RegexExtensions.kt) | 5 | [1](src/commonTest/kotlin/io/github/fenrur/signal/operators/RegexExtensionsTest.kt) |

## Numbers and booleans

Numeric operands use the same type. Kotlin promotes arithmetic on `Byte` and `Short` to `Int`, and on `UByte` and `UShort` to `UInt`. Mutable updates retain the stored type. Integer division by zero reports an arithmetic error.

| Family | Signatures | Tests |
|---|---:|---:|
| [`Boolean`](src/commonMain/kotlin/io/github/fenrur/signal/operators/BooleanExtensions.kt) | 16 | [13](src/commonTest/kotlin/io/github/fenrur/signal/operators/BooleanExtensionsTest.kt) |
| [`Number`](src/commonMain/kotlin/io/github/fenrur/signal/operators/NumberExtensions.kt) | 6 | [2](src/commonTest/kotlin/io/github/fenrur/signal/operators/NumberExtensionsTest.kt) |
| [`Byte`](src/commonMain/kotlin/io/github/fenrur/signal/operators/ByteExtensions.kt) | 37 | [9](src/commonTest/kotlin/io/github/fenrur/signal/operators/ByteExtensionsTest.kt) |
| [`Short`](src/commonMain/kotlin/io/github/fenrur/signal/operators/ShortExtensions.kt) | 37 | [9](src/commonTest/kotlin/io/github/fenrur/signal/operators/ShortExtensionsTest.kt) |
| [`Int`](src/commonMain/kotlin/io/github/fenrur/signal/operators/IntExtensions.kt) | 53 | [22](src/commonTest/kotlin/io/github/fenrur/signal/operators/IntExtensionsTest.kt) |
| [`Long`](src/commonMain/kotlin/io/github/fenrur/signal/operators/LongExtensions.kt) | 53 | [20](src/commonTest/kotlin/io/github/fenrur/signal/operators/LongExtensionsTest.kt) |
| [`Float`](src/commonMain/kotlin/io/github/fenrur/signal/operators/FloatExtensions.kt) | 47 | [12](src/commonTest/kotlin/io/github/fenrur/signal/operators/FloatExtensionsTest.kt) |
| [`Double`](src/commonMain/kotlin/io/github/fenrur/signal/operators/DoubleExtensions.kt) | 47 | [18](src/commonTest/kotlin/io/github/fenrur/signal/operators/DoubleExtensionsTest.kt) |
| [`UByte`](src/commonMain/kotlin/io/github/fenrur/signal/operators/UByteExtensions.kt) | 45 | [8](src/commonTest/kotlin/io/github/fenrur/signal/operators/UByteExtensionsTest.kt) |
| [`UShort`](src/commonMain/kotlin/io/github/fenrur/signal/operators/UShortExtensions.kt) | 45 | [8](src/commonTest/kotlin/io/github/fenrur/signal/operators/UShortExtensionsTest.kt) |
| [`UInt`](src/commonMain/kotlin/io/github/fenrur/signal/operators/UIntExtensions.kt) | 52 | [9](src/commonTest/kotlin/io/github/fenrur/signal/operators/UIntExtensionsTest.kt) |
| [`ULong`](src/commonMain/kotlin/io/github/fenrur/signal/operators/ULongExtensions.kt) | 52 | [9](src/commonTest/kotlin/io/github/fenrur/signal/operators/ULongExtensionsTest.kt) |

## Arrays

The object array and the eight primitive arrays have dedicated overloads. Use `contentEquals` for element-wise comparison.

| Family | Signatures | Tests |
|---|---:|---:|
| [`Array`](src/commonMain/kotlin/io/github/fenrur/signal/operators/ArrayExtensions.kt) | 14 | [3](src/commonTest/kotlin/io/github/fenrur/signal/operators/ArrayExtensionsTest.kt) |
| [`BooleanArray`](src/commonMain/kotlin/io/github/fenrur/signal/operators/BooleanArrayExtensions.kt) | 12 | [2](src/commonTest/kotlin/io/github/fenrur/signal/operators/BooleanArrayExtensionsTest.kt) |
| [`ByteArray`](src/commonMain/kotlin/io/github/fenrur/signal/operators/ByteArrayExtensions.kt) | 17 | [4](src/commonTest/kotlin/io/github/fenrur/signal/operators/ByteArrayExtensionsTest.kt) |
| [`CharArray`](src/commonMain/kotlin/io/github/fenrur/signal/operators/CharArrayExtensions.kt) | 13 | [3](src/commonTest/kotlin/io/github/fenrur/signal/operators/CharArrayExtensionsTest.kt) |
| [`ShortArray`](src/commonMain/kotlin/io/github/fenrur/signal/operators/ShortArrayExtensions.kt) | 16 | [3](src/commonTest/kotlin/io/github/fenrur/signal/operators/ShortArrayExtensionsTest.kt) |
| [`IntArray`](src/commonMain/kotlin/io/github/fenrur/signal/operators/IntArrayExtensions.kt) | 16 | [3](src/commonTest/kotlin/io/github/fenrur/signal/operators/IntArrayExtensionsTest.kt) |
| [`LongArray`](src/commonMain/kotlin/io/github/fenrur/signal/operators/LongArrayExtensions.kt) | 16 | [3](src/commonTest/kotlin/io/github/fenrur/signal/operators/LongArrayExtensionsTest.kt) |
| [`FloatArray`](src/commonMain/kotlin/io/github/fenrur/signal/operators/FloatArrayExtensions.kt) | 16 | [3](src/commonTest/kotlin/io/github/fenrur/signal/operators/FloatArrayExtensionsTest.kt) |
| [`DoubleArray`](src/commonMain/kotlin/io/github/fenrur/signal/operators/DoubleArrayExtensions.kt) | 16 | [3](src/commonTest/kotlin/io/github/fenrur/signal/operators/DoubleArrayExtensionsTest.kt) |

## Ranges and time

`Duration` here is `kotlin.time.Duration`. Discrete ranges offer `step` and `reversed` without materializing a list.

| Family | Signatures | Tests |
|---|---:|---:|
| [`ClosedRange`](src/commonMain/kotlin/io/github/fenrur/signal/operators/ClosedRangeExtensions.kt) | 6 | [1](src/commonTest/kotlin/io/github/fenrur/signal/operators/ClosedRangeExtensionsTest.kt) |
| [`IntRange`](src/commonMain/kotlin/io/github/fenrur/signal/operators/IntRangeExtensions.kt) | 4 | [1](src/commonTest/kotlin/io/github/fenrur/signal/operators/IntRangeExtensionsTest.kt) |
| [`LongRange`](src/commonMain/kotlin/io/github/fenrur/signal/operators/LongRangeExtensions.kt) | 4 | [1](src/commonTest/kotlin/io/github/fenrur/signal/operators/LongRangeExtensionsTest.kt) |
| [`CharRange`](src/commonMain/kotlin/io/github/fenrur/signal/operators/CharRangeExtensions.kt) | 4 | [1](src/commonTest/kotlin/io/github/fenrur/signal/operators/CharRangeExtensionsTest.kt) |
| [`UIntRange`](src/commonMain/kotlin/io/github/fenrur/signal/operators/UIntRangeExtensions.kt) | 4 | [1](src/commonTest/kotlin/io/github/fenrur/signal/operators/UIntRangeExtensionsTest.kt) |
| [`ULongRange`](src/commonMain/kotlin/io/github/fenrur/signal/operators/ULongRangeExtensions.kt) | 4 | [1](src/commonTest/kotlin/io/github/fenrur/signal/operators/ULongRangeExtensionsTest.kt) |
| [`Duration`](src/commonMain/kotlin/io/github/fenrur/signal/operators/DurationExtensions.kt) | 26 | [2](src/commonTest/kotlin/io/github/fenrur/signal/operators/DurationExtensionsTest.kt) |

## Signals and value types

`Combination` includes `combine`, `zip` and tuple types. `combineAll` is also available on `List<Signal<T>>`. Destructuring a signal of a pair or triple produces signals for its individual components.

| Family | Signatures | Tests |
|---|---:|---:|
| [`Signal`](src/commonMain/kotlin/io/github/fenrur/signal/operators/SignalExtensions.kt) | 21 | [34](src/commonTest/kotlin/io/github/fenrur/signal/operators/SignalExtensionsTest.kt) |
| [`MutableSignal`](src/commonMain/kotlin/io/github/fenrur/signal/operators/MutableSignalExtensions.kt) | 3 | [12](src/commonTest/kotlin/io/github/fenrur/signal/operators/MutableSignalExtensionsTest.kt) |
| [`T?`](src/commonMain/kotlin/io/github/fenrur/signal/operators/NullableExtensions.kt) | 8 | [8](src/commonTest/kotlin/io/github/fenrur/signal/operators/NullableExtensionsTest.kt) |
| [`Combinations`](src/commonMain/kotlin/io/github/fenrur/signal/operators/CombinationExtensions.kt) | 13 | [17](src/commonTest/kotlin/io/github/fenrur/signal/operators/CombinationExtensionsTest.kt) |
| [`Pair`](src/commonMain/kotlin/io/github/fenrur/signal/operators/PairExtensions.kt) | 8 | [1](src/commonTest/kotlin/io/github/fenrur/signal/operators/PairExtensionsTest.kt) |
| [`Triple`](src/commonMain/kotlin/io/github/fenrur/signal/operators/TripleExtensions.kt) | 10 | [1](src/commonTest/kotlin/io/github/fenrur/signal/operators/TripleExtensionsTest.kt) |
| [`Result`](src/commonMain/kotlin/io/github/fenrur/signal/operators/ResultExtensions.kt) | 10 | [1](src/commonTest/kotlin/io/github/fenrur/signal/operators/ResultExtensionsTest.kt) |

## Java types on the JVM

The Kotlin extensions use the same imports as above. Java callers can use `SignalExtensions` for common operators and the individual Java type facades such as `BigDecimalSignalExtensions`. See the [Java call sites](src/jvmTest/java/io/github/fenrur/signal/operators/JavaInteropTest.java).

| Family | Signatures | Tests |
|---|---:|---:|
| [`BigDecimal`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/BigDecimalExtensions.kt) | 36 | [6](src/jvmTest/kotlin/io/github/fenrur/signal/operators/BigDecimalExtensionsTest.kt) |
| [`BigInteger`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/BigIntegerExtensions.kt) | 44 | [7](src/jvmTest/kotlin/io/github/fenrur/signal/operators/BigIntegerExtensionsTest.kt) |
| [`Optional`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/OptionalExtensions.kt) | 9 | [2](src/jvmTest/kotlin/io/github/fenrur/signal/operators/OptionalExtensionsTest.kt) |
| [`LocalDate`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/LocalDateExtensions.kt) | 24 | [4](src/jvmTest/kotlin/io/github/fenrur/signal/operators/LocalDateExtensionsTest.kt) |
| [`LocalTime`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/LocalTimeExtensions.kt) | 20 | [3](src/jvmTest/kotlin/io/github/fenrur/signal/operators/LocalTimeExtensionsTest.kt) |
| [`LocalDateTime`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/LocalDateTimeExtensions.kt) | 14 | [3](src/jvmTest/kotlin/io/github/fenrur/signal/operators/LocalDateTimeExtensionsTest.kt) |
| [`ZonedDateTime`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/ZonedDateTimeExtensions.kt) | 18 | [3](src/jvmTest/kotlin/io/github/fenrur/signal/operators/ZonedDateTimeExtensionsTest.kt) |
| [`java.time.Instant`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/JavaInstantExtensions.kt) | 12 | [3](src/jvmTest/kotlin/io/github/fenrur/signal/operators/JavaInstantExtensionsTest.kt) |
| [`java.time.Duration`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/JavaDurationExtensions.kt) | 21 | [3](src/jvmTest/kotlin/io/github/fenrur/signal/operators/JavaDurationExtensionsTest.kt) |
| [`Period`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/PeriodExtensions.kt) | 14 | [2](src/jvmTest/kotlin/io/github/fenrur/signal/operators/PeriodExtensionsTest.kt) |
| [`UUID`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/UUIDExtensions.kt) | 10 | [2](src/jvmTest/kotlin/io/github/fenrur/signal/operators/UUIDExtensionsTest.kt) |
| [`URI`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/URIExtensions.kt) | 15 | [2](src/jvmTest/kotlin/io/github/fenrur/signal/operators/URIExtensionsTest.kt) |
| [`Path`](src/jvmMain/kotlin/io/github/fenrur/signal/operators/PathExtensions.kt) | 15 | [2](src/jvmTest/kotlin/io/github/fenrur/signal/operators/PathExtensionsTest.kt) |

On `Signal<Optional<T>>`, `isPresent` and `isAbsent` inspect the optional contents. `BigDecimal` division uses the dividend scale and `HALF_EVEN` rounding by default. Call `divide` to choose a scale and rounding mode. For `ZonedDateTime`, `gt` and `lt` compare instants. The generic `eq` and `neq` compare the whole value, including its zone. For the same instant in two different zones, `gt`, `lt` and `eq` all return false. Compare the projected instants for timeline equality. `Path` and `URI` operators work on the supplied values without reading the filesystem or accessing the network.

Each signature count includes overloads and mutable operations. The tests column counts test methods in the linked file. To run the operator suites on the JVM, use `./gradlew jvmTest --tests '*operators.*'` with JDK 17.
