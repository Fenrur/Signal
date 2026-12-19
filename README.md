# Signal

**Reactive state for Kotlin Multiplatform.** Read the current value with `.value`, derive new signals with Kotlin operators and subscribe to changes. The same code runs on the JVM, JavaScript, WebAssembly and Kotlin/Native.

[![Maven Central](https://img.shields.io/maven-central/v/io.github.fenrur/signal)](https://central.sonatype.com/artifact/io.github.fenrur/signal)
[![CI](https://github.com/Fenrur/Signal/actions/workflows/ci.yml/badge.svg)](https://github.com/Fenrur/Signal/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

> [!NOTE]
> **Signal 4.0.0** · [Build from source](#build-from-source) · [Migrate from 3.0.1](#migrating-from-301) · [Read the 3.0.1 docs](https://github.com/Fenrur/Signal/blob/v3.0.1/README.md)

[Install](#installation) · [Operators](#operators) · [Batching](#propagation-and-batching) · [Errors](#errors-and-recovery) · [Bindings](#bindings-and-ownership) · [Flow and Java](#integrations) · [Troubleshooting](#troubleshooting)

## Quick start

A cart starts with two items at $3 each. Change both the quantity and the unit price in one edit. The receipt should update once.

```kotlin
import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*

fun main() {
    val quantity = mutableSignalOf(2)
    val unitPrice = mutableSignalOf(3)
    val total = quantity * unitPrice

    val stop = total.subscribe { result -> println(result.getOrThrow()) }
    try {
        batch {
            quantity.increment()
            check(total.value == 9)
            unitPrice.value = 5
        }
        check(total.value == 15)
    } finally {
        stop()
    }
}
```

```text
6
15
```

- `total` is a `Signal<Int>` that tracks both operands.
- `subscribe` immediately delivers the current `Result<Int>`, so the first line is `6`.
- Inside `batch`, a read sees `9`. The listener receives only the final `15` when the batch ends.
- `stop()` detaches this listener. The total is still readable.

[See the matching regression test](src/commonTest/kotlin/io/github/fenrur/signal/audit/AccumulatorObservationTest.kt).

Use Signal when a consumer needs the **current state**. A batch or concurrent writes can combine several changes into one notification. If every individual event must be retained, store those events separately.

## Installation

Signal builds with Kotlin 2.1.20. **JVM consumers need Java 17 or newer.** Set the Kotlin JVM target to at least 17, including in modules that inline `batch` or `filterIsInstance`.

### Gradle

In a Kotlin/JVM app, use the multiplatform coordinate and let Gradle select the JVM variant. Paste the quick start into `src/main/kotlin/Main.kt`.

```kotlin
// build.gradle.kts
repositories { mavenCentral() }
kotlin { jvmToolchain(17) }

dependencies {
    implementation("io.github.fenrur:signal:4.0.0")
}
```

<details>
<summary><strong>Kotlin Multiplatform, Maven and the 10 supported targets</strong></summary>

For Kotlin Multiplatform, put the dependency in `commonMain`.

```kotlin
// build.gradle.kts
repositories { mavenCentral() }
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.fenrur:signal:4.0.0")
        }
    }
}
```

Maven consumers use the JVM artifact.

```xml
<dependency>
    <groupId>io.github.fenrur</groupId>
    <artifactId>signal-jvm</artifactId>
    <version>4.0.0</version>
</dependency>
```

| Runtime | Targets |
| --- | --- |
| JVM | Java 17 or newer |
| JavaScript and WebAssembly | JS and Wasm JS in browsers and Node.js, Wasm WASI in Node.js |
| Desktop native | Linux x64, Windows x64, macOS x64 and ARM64 |
| iOS | ARM64 devices and ARM64 simulators |

The [build](build.gradle.kts) declares Kotlin's standard library and `kotlinx-coroutines-core` at runtime. Reactive Streams is optional on the JVM. Ordinary reads, updates and subscriptions require no coroutine scope.

</details>

### Build from source

From this checkout, use JDK 17 to run the [Kotlin client](src/compileTest/Client.kt) and the [operator catalogue example](OPERATORS.md).

```sh
./gradlew --dependency-verification strict checkSignalClient
```

To test local changes in a Kotlin/JVM app, place this checkout in a sibling directory named `signal`. Add this line to the app's `settings.gradle.kts` to resolve the dependency from the checkout. Remove it to use Maven Central again.

```kotlin
includeBuild("../signal")
```

## Choosing a signal

| What you need | Kotlin API | What it does |
| --- | --- | --- |
| Share read access | `Signal<T>` | Read `.value` or subscribe. Use `signalOf(value)` for a constant. |
| Observe changes | `val stop = source.subscribe { result -> … }` | The [listener](src/commonMain/kotlin/io/github/fenrur/signal/SubscribeListener.kt) receives `Result<T>`. Call `stop()` to unsubscribe. |
| Own writable state | `mutableSignalOf(value)` | Assign `.value` or atomically call `update { … }`. |
| Compute a value | `source.map { … }` or `combine(a, b) { x, y -> … }` | Track the inputs passed to the operator. |
| Switch the source | `bindableSignalOf(initialSignal = source)` | Keep observers attached while `bindTo` changes the source. |
| Switch and write through | `bindableMutableSignalOf(initialSignal = source)` | Forward writes to the selected `MutableSignal<T>`. |
| Inspect either binding | `BindingView<T>` | Check `isBound()` or `currentSignal()` without granting rebinding rights. |

Expose `Signal<T>` to consumers and keep the `MutableSignal<T>` where updates belong. The Kotlin fragments below fit inside `main` with the two [quick start](#quick-start) imports.

```kotlin
val stock = mutableSignalOf(10)
val available: Signal<Int> = stock
val remaining by available

stock.update { it - 1 }
check(remaining == 9)
```

Use `var count by mutableSignalOf(0)` for a writable delegate. For concurrent increments, keep the signal handle and use `update { it + 1 }`. A read followed by a separate assignment can lose a concurrent update.

## Operators

The [operator catalogue](OPERATORS.md) links **1,358 overloads across 58 families** to their implementations and tests. Import `io.github.fenrur.signal.operators.*` for common and JVM extensions.

| Task | Start with | Reference |
| --- | --- | --- |
| Transform a value or write through a conversion | `map`, `bimap` | [Signals and value types](OPERATORS.md#signals-and-value-types) |
| Track several inputs | `combine`, `zip`, `combineAll` | [Combinations](src/commonMain/kotlin/io/github/fenrur/signal/operators/CombinationExtensions.kt) |
| Follow the selected signal | `flatMap`, `switchMap`, `flatten`, `ifElse` | [Switching sources](#bindings-and-ownership) |
| Handle missing data | `mapPresent`, `orDefault`, `filterNotNull` | [Nullable values](src/commonMain/kotlin/io/github/fenrur/signal/operators/NullableExtensions.kt) |
| Keep history | `scan`, `runningReduce`, `pairwise` | [Observed changes](#observed-changes) |
| Query or edit a collection | `mapElements`, `groupBy`, `getOrNull`, `put` | [Collections](OPERATORS.md#collections-and-sequences) · [Arrays](OPERATORS.md#arrays) |
| Calculate or compare | `+`, `*`, `gt`, `eq`, `and` | [Numbers and booleans](OPERATORS.md#numbers-and-booleans) |
| Work with text, ranges or time | `trim`, `matches`, `contains`, `inWholeSeconds` | [Text](OPERATORS.md#text) · [Ranges and time](OPERATORS.md#ranges-and-time) |
| Use JVM types | `BigDecimal`, `Optional`, `LocalDate`, `Path` | [Java types](OPERATORS.md#java-types-on-the-jvm) |

### Track the value that can change

A signal argument stays reactive. Passing `.value` captures a snapshot. Reading another signal inside `map` does not register it as a dependency. Use `combine` or a two-signal operator to track both inputs.

```kotlin
val prices = mutableSignalOf(mapOf("tea" to 3, "coffee" to 5))
val selected = mutableSignalOf("tea")
val fixed = prices[selected.value]
val current = prices[selected].orDefault(0)

selected.value = "coffee"
check(fixed.value == 3)
check(current.value == 5)

prices["coffee"] = 6
check(current.value == 6)
```

Use `map` to transform a whole collection and `mapElements` to transform its members. Declare editable collections as `MutableSignal<List<T>>`, `MutableSignal<Set<T>>` or `MutableSignal<Map<K, V>>`. Edits through the signal replace the collection. Mutating a collection or array obtained from `.value` bypasses notification.

<details>
<summary><strong>Filtering, conditional branches and array updates</strong></summary>

- `filter { … }` starts with the current value even if it fails the predicate. Later rejected values leave the last accepted value in place. `distinctUntilChangedBy` keeps the previous object while its key stays equal.
- `mapNotNull`, `filterNotNull` and `filterIsInstance<T>` require a valid first result and retain the last matching result thereafter. Use `mapPresent` to propagate `null` or `orDefault` to supply a fallback. A runtime check for `List<String>` cannot validate every element.
- `enabled.ifElse(primary, fallback)` follows the selected branch. A signal supplied to `orDefault` is observed only while the main value is null. Errors in an inactive branch cannot mask a present value.
- Use `items.getOrNull(index)` for a missing position. Strict edits throw `IndexOutOfBoundsException` before changing anything. For object and primitive arrays, `items[i] = value` checks the current bounds on each update attempt and copies only on change. Floating-point arrays compare `toBits()`, so repeated `NaN` values compare equal and signed zeros differ.

</details>

## Propagation and batching

**Glitch-free propagation** means that a combined calculation uses the same revision of a shared input along every path. In this [diamond](src/commonTest/kotlin/io/github/fenrur/signal/ConcurrencyAndGlitchFreeTest.kt), changing `x` from `1` to `2` takes the sum directly from `5` to `10`. The listener never sees `7` or `8` from mixing old and new values.

```text
           ┌── x * 2   (2 → 4) ──┐
x (1 → 2) ─┤                     ├── sum (5 → 10)
           └── x * 3   (3 → 6) ──┘
```

Separate reads of `a.value` and `b.value` can see different revisions. Choose the operation that matches what should trigger a notification.

| Operation | When an observer can receive a new result |
| --- | --- |
| `combine(a, b) { x, y -> … }` | Either input changes the result. Supports two to six inputs. |
| `zip(a, b)` | Either input changes the current pair. There is no queue of unmatched items. |
| `signals.combineAll()` | An input changes the current list, in source order. |
| `a.withLatestFrom(b)` | The primary `a` changes and the sampled result differs. A change to `b` alone stays silent. |

### Reading versus subscribing

An explicit read of `withLatestFrom` samples both inputs. A new subscription gets its own current sample. Neither operation updates what an existing subscriber last received.

```kotlin
val submit = mutableSignalOf(0)
val draft = mutableSignalOf("first")
val submitted = submit.withLatestFrom(draft) { _, text -> text }
val seen = mutableListOf<String>()
val stop = submitted.subscribe { seen.add(it.getOrThrow()) }
try {
    draft.value = "revised"
    check(submitted.value == "revised")
    check(seen == listOf("first"))

    submit.increment()
    check(seen == listOf("first", "revised"))
} finally {
    stop()
}
```

<details>
<summary><strong>What if someone subscribes halfway through a batch?</strong></summary>

Each observer remembers its own primary value. Consider `a.withLatestFrom(b, Int::plus)` starting with `a = 1` and `b = 10`.

| Step | First listener | Second listener |
| --- | --- | --- |
| First listener subscribes | Receives `11` | — |
| Begin a batch, set `a = 2`, then subscribe again | No change | Receives `12` |
| Set `b = 20`, then `a = 1` and end the batch | No change | Receives `21` |

The primary returned to `1`, the first listener's original value. Only the second listener started at `2`. [Sampling tests](src/commonTest/kotlin/io/github/fenrur/signal/impl/WithLatestFromSignalTest.kt) cover both subscriptions.

</details>

### Observed changes

`scan`, `runningReduce` and `pairwise` track changes that reach them. For a source starting at `1`, followed by writes of `2` and `3`, the observation pattern matters.

| Scenario | `source.scan(0, Int::plus)` |
| --- | --- |
| Subscribed throughout, two separate writes | Receives `1`, `3`, `6` |
| Subscribed throughout, both writes in one `batch` with no intervening read | Receives `1`, `4` |
| No subscribers or reads between writes | The next read returns `4` |

`runningReduce` uses the first value once. `pairwise()` starts with `(1, 1)`. Separate writes inside another listener still contribute to an observed accumulator. [Accumulator tests](src/commonTest/kotlin/io/github/fenrur/signal/audit/AccumulatorObservationTest.kt) cover nested updates.

### Batching

`batch { … }` returns the block's result. It defers change notifications until the outermost batch ends. A new subscriber still receives its available initial result immediately. Writes are visible inside the block and survive exceptions. If the block throws, pending changes still flush. A failure during that flush is attached to the original exception.

The queue is shared. Overlapping batches can delay each other across independent graphs. Use a single immutable state object with `update` when multiple fields must change atomically for readers. [Batch observation tests](src/commonTest/kotlin/io/github/fenrur/signal/audit/BatchObservationTest.kt) show the boundary.

### Thread safety

- Use `update` for atomic read-modify-write operations. Keep transforms pure because a concurrent write can cause a retry. Protect mutable objects stored inside a signal separately.
- Equal results suppress duplicate callbacks. If application equality throws during notification filtering, the revision is delivered.
- Each subscription serializes its callbacks. The delivering thread can change. Pass request identity explicitly, since `ThreadLocal` values belong to the delivering thread. A slow listener can delay unrelated observers, so dispatch UI or blocking work to the appropriate thread.
- `stop()` removes one subscription. `close()` detaches the signal from its sources and stops new delivery. An in-flight callback can finish. Closing a projection does not guarantee a frozen value on subsequent reads.

## Errors and recovery

Operators such as `map` and `combine` compute their initial result when constructed. An invalid initial value can throw before you subscribe. Once the view exists, `.value` throws the current error and `subscribe` delivers it as a `Result.failure`. A later input can restore the view without resubscribing.

```kotlin
val people = mutableSignalOf(2)
val share = signalOf(12) / people
val seen = mutableListOf<Result<Int>>()
val stop = share.subscribe { seen.add(it) }
try {
    people.value = 0
    check(seen.last().exceptionOrNull() is ArithmeticException)
    people.value = 3
    check(seen.last().getOrThrow() == 4)
} finally {
    stop()
}
```

<details>
<summary><strong>Listener errors, side effects and logging</strong></summary>

- A listener that throws on its first callback is detached. An immediate exception propagates from `subscribe`. A delayed first exception is isolated. Exceptions on later callbacks leave the subscription active. Handle expected failures with `result.fold(onSuccess = …, onFailure = …)`.
- `onEach`, `tap` and `log` act on the initial value and subsequent changes observed by the returned view. Keep that view subscribed for continuous observation. Closing it stops new actions.
- Built-in `toString()` methods omit values. Plain `log()` prints them. Use `source.log("Account") { "updated" }` when the value is private. The logger escapes control characters and truncates prefixes at 128 characters and values at 1,024, adding an ellipsis.

</details>

<details>
<summary><strong>Writing through a conversion with <code>bimap</code></strong></summary>

```kotlin
val text = mutableSignalOf("001")
val number = text.bimap(forward = { it.toInt() }, reverse = { it.toString() })

number.update { it }
check(text.value == "001")
number.value = 1
check(text.value == "1")
```

An unchanged `update` preserves the original representation. Direct assignment runs the reverse conversion. A failed conversion throws to the writer and reaches subscribers through the normal delivery queue. A successful write can recover the view even when the underlying value stays equal. [Writable mapping tests](src/commonTest/kotlin/io/github/fenrur/signal/impl/BimappedSignalTest.kt) cover nested projections.

</details>

## Bindings and ownership

Use `flatMap` or its alias `switchMap` when a signal determines the next source. Use `flatten()` for a `Signal<Signal<T>>`. Use `bindTo` when application code chooses when to switch. A writable binding forwards edits to its current source.

```kotlin
val personal = mutableSignalOf("Home")
val work = mutableSignalOf("Office")
val editor = bindableMutableSignalOf(initialSignal = personal)
try {
    editor.bindTo(work)
    editor.value = "Studio"
    check(personal.value == "Home")
    check(work.value == "Studio")
} finally {
    editor.close()
}
check(!work.isClosed)
```

By default, the caller owns both sources. With `takeOwnership = true`, a successful replacement closes the previous source and closing the proxy closes its current source. Avoid sharing ownership between proxies.

<details>
<summary><strong>Unbound values, failed switches and cycles</strong></summary>

- `bindableSignalOf<String?>(initialSignal = null)` starts unbound. Reading throws `IllegalStateException`. A subscriber receives the failure and can recover when a source is bound. `initialValue = null` creates a bound nullable value.
- Both proxy types reject circular bindings. `BindableSignal.wouldCreateCycle(proxy, candidate)` lets you check a proposed switch. Writable proxies also reject closed sources.
- If validation or subscription setup fails, the old binding remains active and the caller keeps the replacement. If cleanup fails after a switch, the new binding is already active. Closing attempts all cleanup and attaches secondary failures to the first.
- Rebinding to an equal object exposes the new instance. Direct callbacks can be suppressed by equality while a projected field changes. Assigning an equal object to `mutableSignalOf` retains the stored instance.
- `flatten` keeps the previous connection while preparing a new one. A refused subscription can be retried on read. A failing selector needs a changed input. Changing the selection or rebinding a proxy can break a cycle and restore delivery.

See [binding tests](src/commonTest/kotlin/io/github/fenrur/signal/AbstractBindableSignalTest.kt) and [selection tests](src/commonTest/kotlin/io/github/fenrur/signal/audit/SelectionReviewTest.kt).

</details>

## Integrations

| Direction | Adapter | Important behavior |
| --- | --- | --- |
| Signal → Kotlin Flow | `asFlow()` | A failed result terminates collection. |
| Signal → Kotlin Flow of results | `asResultFlow()` | Collect failures and recoveries in the same stream. |
| Kotlin StateFlow → Signal | `asSignal(scope)` | A `MutableStateFlow` receiver gives a writable view. |
| JDK `Flow.Publisher` → Signal | `asJdkPublisher(initial = …)` | Returns a signal backed by a JDK publisher. |
| Reactive Streams `Publisher` ↔ Signal | `asSignal(initial = …)`, `asReactiveStreamsPublisher()` | JVM only. Requires the optional Reactive Streams API. |

### Kotlin coroutines

Declare `implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")` in the source set that uses coroutine types.

```kotlin
import io.github.fenrur.signal.*
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

suspend fun main() = coroutineScope {
    val count = MutableStateFlow(1)
    val state = count.asSignal(this)
    try {
        state.update { it + 1 }
        check(count.value == 2)
        check(state.asFlow().first() == 2)
    } finally {
        state.close()
    }
}
```

Both Flow adapters subscribe on collection and detach on cancellation. Their default buffer keeps up to **64 pending items** and drops the oldest on overflow. A slow `asResultFlow()` collector can miss intermediate failures as well as values. Closing the observed built-in signal drains buffered items and completes collection.

A StateFlow adapter collects while observed. A read can pick up an external change before the collector resumes. Closing the adapter stops collection and retains the last published value. Third-party signals can implement [CloseObservable](src/commonMain/kotlin/io/github/fenrur/signal/CloseObservable.kt) to support automatic Flow completion. Otherwise cancel collection explicitly.

### Java

Use `Signals` for factories, `SignalExtensions` for common operators and `JdkSignals` for Java callbacks. This example runs on Java 17 without the optional Reactive Streams dependency.

```java
import io.github.fenrur.signal.JdkSignals;
import io.github.fenrur.signal.Signals;
import io.github.fenrur.signal.operators.SignalExtensions;

public class Example {
    public static void main(String[] args) throws Exception {
        var count = Signals.mutableSignalOf(2);
        var doubled = SignalExtensions.map(count, n -> n * 2);
        try (var subscription = JdkSignals.subscribe(
                doubled, System.out::println, Throwable::printStackTrace)) {
            count.setValue(3);
        }
    }
}
```

This prints `4` and `6`. The handle detaches the listener at the end of the block. For a JDK publisher, call `JdkSignals.fromPublisher(publisher, initial)`. See the [Java client](src/compileTest/JavaClient.java) for error handling and [Java operator examples](src/jvmTest/java/io/github/fenrur/signal/operators/JavaInteropTest.java) for type-specific facades.

<details>
<summary><strong>Publisher startup, demand and cancellation on the JVM</strong></summary>

For `org.reactivestreams.Publisher`, add `implementation("org.reactivestreams:reactive-streams:1.0.4")` to the JVM dependencies. JDK `java.util.concurrent.Flow.Publisher` support is inbound only.

**Publisher to signal.** Each adapter connects lazily on the first observation. Reading `.value` alone does not connect. Subscribers share one connection. If the last observer leaves before termination, a later observer can reconnect.

- Supply `initial` before an immediate read or eager operation such as `map`. Without it, subscribe directly. The first callback waits for an item or terminal failure and `.value` throws `IllegalStateException` while waiting.
- Use named arguments for numeric publishers. `publisher.asSignal(initial = 42L)` supplies state. `publisher.asSignal(request = 42L)` requests 42 items once per connection. Default demand is `Long.MAX_VALUE`. The same names apply to `asJdkPublisher`.
- Normal completion retains the last item or explicit initial value. Empty completion without either produces `NoSuchElementException`. Failures are retained for future subscribers. A terminated connection never reconnects. Close the adapter explicitly to complete a Flow collected from it.
- A nullable initial value is valid for a nullable type. An incoming `onNext(null)` fails the connection.

**Signal to Reactive Streams.** The first positive request samples current state, including writes visible inside a batch. A request inside `onSubscribe` defers delivery until that callback returns. If the signal has no first item yet, the request remains outstanding.

Later changes without demand are dropped. While a callback is busy, each subscription queues up to 256 items. At capacity, a newer value with demand replaces the last waiting item. Cancellation clears queued items and pending terminal callbacks. A callback in progress can finish. Nonpositive demand, nulls and failures terminate the subscription. Closure is checked on subscription and subsequent requests.

[Publisher lifecycle tests](src/jvmTest/kotlin/io/github/fenrur/signal/reactive/PublisherLifecycleTest.kt) · [Demand and cancellation tests](src/jvmTest/kotlin/io/github/fenrur/signal/reactive/SignalPublisherProtocolTest.kt)

</details>

## Migrating from 3.0.1

Set the JVM target to 17, update the dependency and **recompile consumers**, including modules that inline `batch` or `filterIsInstance`. Check the [accepted Kotlin calls](src/compileTest/Client.kt) and [calls rejected by the compiler](src/compileTest/Bindings.kt) when adapting overloads.

| Existing usage | Change for 4.0 |
| --- | --- |
| A writable proxy being a `BindableSignal<T>` | Use the covariant `BindingView<T>` for inspection. Both rebindable interfaces are invariant. A `BindableMutableSignal<Any>` cannot write through a `MutableSignal<String>`. |
| Positional `null` or a signal as stored data | Name `initialSignal` to bind a source or `initialValue` to store the argument itself. |
| Casting the result of `signalOf` to a mutable signal | Create writable state with `mutableSignalOf`. Assigning an equal value now preserves the stored instance. |
| A nullable or untyped initial value | Start typed filters with a matching value or provide a fallback. |
| Counting the first value twice in `runningReduce` | The first result is now the initial input. For the old double seed, use `source.scan(source.value, accumulator)`. |
| Invalid indices or a zero divisor | `removeAt` throws on invalid positions. Integer division and remainder by zero raise `ArithmeticException` on every target. |
| A numeric publisher argument or a legacy constructor | Name `initial` or `request`. Prefer the adapter extensions over the deprecated `initial` and `hasInitial` constructors. |
| Signal values in diagnostics or an open Flow after closing | Format values explicitly. Closing the observed built-in signal now completes its Flow. |

## Troubleshooting

| Symptom | Check first |
| --- | --- |
| A derived value looks stale | Pass all changing inputs to [`combine` or a signal overload](#track-the-value-that-can-change). A plain value captures a snapshot. |
| An edit produces no notification | Check for equal results, a batch, concurrent writes or in-place collection mutation. For `withLatestFrom`, check [which input changed](#reading-versus-subscribing). |
| A side effect runs only once | Keep the result of `onEach` subscribed. For UI rendering, subscribe directly to the value you display. |
| A calculation throws before the first callback | Inspect its initial inputs. A publisher may need `initial`, a proxy may need a binding, or a filter may need a valid seed. |
| The compiler cannot resolve an operator | Import `io.github.fenrur.signal.operators.*` and check the receiver type in [OPERATORS.md](OPERATORS.md). JVM-only extensions belong in `jvmMain`. |

## Contributing

Run the tests and external clients with JDK 17. On Windows, use `gradlew.bat`.

```sh
./gradlew --dependency-verification strict jvmTest jvmApiCheck checkBindingTypes checkSignalClient checkJavaClient
```

| Area | Start here | Verify with |
| --- | --- | --- |
| Public types and factories | [Signal.kt](src/commonMain/kotlin/io/github/fenrur/signal/Signal.kt) · [Signals.kt](src/commonMain/kotlin/io/github/fenrur/signal/Signals.kt) | [Kotlin contracts](src/compileTest/Bindings.kt) · [JVM API](api/signal.api) |
| An operator | [Catalogue and tests by type](OPERATORS.md) | `./gradlew jvmTest --tests '*operators.*' checkOperatorCatalogue` |
| Propagation and subscription order | [ReadPass](src/commonMain/kotlin/io/github/fenrur/signal/impl/ReadPass.kt) · [SignalGraph](src/commonMain/kotlin/io/github/fenrur/signal/impl/SignalGraph.kt) | [Batch and recovery tests](src/commonTest/kotlin/io/github/fenrur/signal/audit) · [Concurrent tests](src/multiThreadedTest/kotlin/io/github/fenrur/signal) |
| Stream adapters | [JVM adapters](src/jvmMain/kotlin/io/github/fenrur/signal/Signals.jvm.kt) · [Java API](src/jvmMain/kotlin/io/github/fenrur/signal/JdkSignals.kt) | [Flow delivery](src/commonTest/kotlin/io/github/fenrur/signal/coroutines/FlowDeliveryTest.kt) · [Publisher tests](src/jvmTest/kotlin/io/github/fenrur/signal/reactive) |

## License

[MIT](LICENSE) © 2026 Livio TINNIRELLO
