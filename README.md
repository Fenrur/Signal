# Signal

[![Maven Central](https://img.shields.io/maven-central/v/io.github.fenrur/signal)](https://central.sonatype.com/artifact/io.github.fenrur/signal)
[![Build](https://github.com/Fenrur/Signal/actions/workflows/ci.yml/badge.svg)](https://github.com/Fenrur/Signal/actions/workflows/ci.yml)
[![Kotlin](https://img.shields.io/badge/kotlin-2.1.20-blue.svg?logo=kotlin)](http://kotlinlang.org)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

A reactive signal library for Kotlin Multiplatform, inspired by [SolidJS signals](https://www.solidjs.com/docs/latest/api#createsignal) and Kotlin StateFlow.

### Platforms

| JVM | JS | WasmJS | WasmWASI | Linux x64 | macOS x64 | macOS ARM64 | Windows x64 | iOS ARM64 | iOS Simulator ARM64 |
|:---:|:--:|:------:|:--------:|:---------:|:---------:|:-----------:|:-----------:|:---------:|:-------------------:|
| :white_check_mark: | :white_check_mark: | :white_check_mark: | :white_check_mark: | :white_check_mark: | :white_check_mark: | :white_check_mark: | :white_check_mark: | :white_check_mark: | :white_check_mark: |

### Quick Example

```kotlin
import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*

val count = mutableSignalOf(0)
val doubled = count.map { it * 2 }

doubled.subscribe { it.onSuccess { v -> println("doubled = $v") } }
// prints: doubled = 0

count.value = 5
// prints: doubled = 10
```

## Features

- **Glitch-free propagation** — shared inputs are sampled once per validation pass, including in diamonds
- **Thread safety** — atomic updates and serialized delivery per subscription
- **[Operators by type](OPERATORS.md)** — transformations, collections, numbers, arrays, text, time and Java types
- **Batching** -- group multiple signal updates together to defer notifications and avoid intermediate states
- **Bindable signals** -- dynamically switch the source signal at runtime with automatic circular binding detection
- **Property delegates** -- use signals as Kotlin `by` delegates for seamless integration
- **Coroutines Flow interop** -- bidirectional conversion between Signal and `StateFlow` / `MutableStateFlow`
- **Reactive Streams interop** -- convert to/from `org.reactivestreams.Publisher` (JVM)
- **Dependencies** — Kotlin standard library and `kotlinx-coroutines-core` at runtime. Reactive Streams is optional on JVM.

## Table of Contents

- [Installation](#installation)
- [Core Concepts](#core-concepts)
  - [Signal](#signal)
  - [MutableSignal](#mutablesignal)
  - [BindableSignal](#bindablesignal)
  - [BindableMutableSignal](#bindablemutablesignal)
- [Operators](#operators)
  - [Transformation](#transformation) | [Filtering](#filtering) | [Combination](#combination)
  - [Boolean](#boolean) | [Numeric](#numeric) | [Comparison](#comparison)
  - [String](#string) | [Collections](#collections) | [Utility](#utility)
  - [MutableSignal Modifiers](#mutablesignal-modifiers)
- [Batching](#batching)
- [Glitch-Free Semantics](#glitch-free-semantics)
- [Integrations](#integrations)
  - [Coroutines Flow](#kotlin-coroutines-flow) | [Reactive Streams](#reactive-streams-jvm-only) | [Java Flow](#java-flow-jvm-only)
- [Thread Safety](#thread-safety)
- [License](#license)

## Installation

The examples below target version 4.0.0. Until it is published, use a local build to try the new API.

### Kotlin Multiplatform

```kotlin
// build.gradle.kts
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                implementation("io.github.fenrur:signal:4.0.0")
            }
        }
    }
}
```

### JVM / Android only

The JVM artifact requires **Java 17**. Set the Kotlin JVM target to 17 or higher, including in modules that inline `batch` or `filterIsInstance`. The library is built with a JDK 17 toolchain and JVM 17 bytecode.

```kotlin
dependencies {
    implementation("io.github.fenrur:signal-jvm:4.0.0")
}
```

### Maven

```xml
<dependency>
    <groupId>io.github.fenrur</groupId>
    <artifactId>signal-jvm</artifactId>
    <version>4.0.0</version>
</dependency>
```

## Migrating from 3.0.1

- `BindableSignal<T>` and `BindableMutableSignal<T>` now share `BindingView<out T>`. A writable proxy accepts only `MutableSignal<T>` with the same type argument. Change parameters that only inspect a binding to `BindingView<T>` and keep the typed proxy for `bindTo`. Recompile clients after upgrading.
- Built-in signals omit values from `toString()`. Use explicit formatting for diagnostics. Closing a built-in signal completes its Kotlin flows.
- `signalOf` creates an immutable signal. Use `mutableSignalOf` for a writable binding.
- `filterNotNull` and `filterIsInstance` require a valid initial value. Both throw `IllegalStateException` otherwise. Use `orDefault` when a nullable source needs a fallback.
- `runningReduce` now counts the first value once. For the input 10 followed by 5, addition yields 10 followed by 15. Use `source.scan(source.value, accumulator)` to preserve the previous double seed.
- Integer division and remainder by zero raise `ArithmeticException` on all targets. A nonzero divisor allows the derived signal to recover.
- `removeAt` now checks list bounds just like `set` and `updateAt`. An invalid index throws `IndexOutOfBoundsException` without changing the list. For floating-point inputs, `minOrNull` and `minOfOrNull` propagate `NaN`.

## Core Concepts

### Signal

A `Signal<T>` is a read-only reactive container that holds a value and notifies subscribers when it changes.

```kotlin
import io.github.fenrur.signal.*

val count: Signal<Int> = signalOf(0)

// Read the current value
println(count.value) // 0

// Subscribe to changes
val unsubscribe = count.subscribe { result ->
    result.fold(
        onSuccess = { value -> println("Value: $value") },
        onFailure = { error -> println("Error: $error") }
    )
}

// Use as Kotlin property delegate
val currentCount by count
println(currentCount) // 0

// Unsubscribe when done
unsubscribe()

// Close the signal when no longer needed
count.close()
```

### MutableSignal

A `MutableSignal<T>` extends `Signal<T>` with write capabilities.

```kotlin
val count = mutableSignalOf(0)

// Read and write
println(count.value) // 0
count.value = 5
println(count.value) // 5

// Atomic updates
count.update { it + 1 }
println(count.value) // 6

// Use as read-write property delegate
var delegatedCount by count
delegatedCount = 10
println(count.value) // 10
```

### BindableSignal

A `BindableSignal<T>` is a read-only signal that acts as a proxy to another `Signal`. It allows you to dynamically switch the underlying signal at runtime while maintaining subscriptions.

A successful `bindTo` makes the replacement's instance readable immediately, even when it compares equal to the old value. Projections see that instance too. Direct subscribers receive a callback only when the observable result changes. For example, if two rows compare equal by ID but have different labels, a subscriber to `proxy.map { it.label }` sees the new label.

```kotlin
val bindable = bindableSignalOf<Int>()

// Bind to a source signal
val source1 = signalOf(10)
bindable.bindTo(source1)
println(bindable.value) // 10

// Switch to a different source -- subscribers are automatically notified
val source2 = mutableSignalOf(100)
bindable.bindTo(source2)
println(bindable.value) // 100

source2.value = 200
println(bindable.value) // 200
```

<details>
<summary><strong>Factory Functions</strong></summary>

```kotlin
// Create unbound (throws on value access until bound)
val unbound = bindableSignalOf<String>()

// Create with initial signal binding
val withSignal = bindableSignalOf(initialSignal = signalOf(42))
println(withSignal.value) // 42

// Create with initial value (creates internal signal automatically)
val withValue = bindableSignalOf(initialValue = "Hello")
println(withValue.value) // "Hello"

// Check binding state
println(withSignal.isBound())        // true
println(withSignal.currentSignal())  // returns the bound Signal
```

</details>

<details>
<summary><strong>Ownership Mode</strong></summary>

When `takeOwnership = true`, the bindable signal takes ownership of bound signals and closes them automatically:

```kotlin
val bindable = bindableSignalOf<Int>(takeOwnership = true)

val source1 = signalOf(1)
bindable.bindTo(source1)

val source2 = signalOf(2)
bindable.bindTo(source2)
println(source1.isClosed) // true - automatically closed on rebind

bindable.close()
println(source2.isClosed) // true - closed when bindable closes
```

</details>

<details>
<summary><strong>Circular Binding Detection</strong></summary>

The library automatically detects and prevents circular bindings that would cause infinite loops:

```kotlin
val a = bindableSignalOf(1)
val b = bindableSignalOf<Int>()
val c = bindableSignalOf<Int>()

b.bindTo(a)
c.bindTo(b)

// This would create a cycle: a -> b -> c -> a
a.bindTo(c) // Throws IllegalStateException: "Circular binding detected"

// You can check for cycles before binding
if (!BindableSignal.wouldCreateCycle(a, c)) {
    a.bindTo(c)
}
```

</details>

### BindableMutableSignal

A `BindableMutableSignal<T>` acts as a proxy to another `MutableSignal`. Read and write operations are forwarded to the bound source.

Writable proxies reject closed sources, both at construction and on replacement. Both proxy types validate a replacement and prepare any required subscription before switching. If setup fails, the old binding stays active and the caller retains ownership of the replacement. Cleanup failures after a successful switch are reported with the new binding already active. Closing tries every cleanup, then reports the first error with any additional failures attached.

Use `initialSignal` to bind a source and `initialValue` to store a value. Both binding factories reject a positional `null` in Kotlin. For example, a writable proxy for `Any` cannot bind a `MutableSignal<String>`. Pass `initialValue = strings` explicitly to store the signal object.

```kotlin
val unbound = bindableMutableSignalOf<String?>(initialSignal = null)
val nullable = bindableMutableSignalOf<String?>(initialValue = null)
check(!unbound.isBound() && nullable.isBound() && nullable.value == null)

val strings = mutableSignalOf("start")
val binding = bindableMutableSignalOf(initialSignal = strings)
val stored = bindableMutableSignalOf<Any>(initialValue = strings)
stored.value = 42
check(binding.value == "start")
```

With ownership enabled, a source reclaimed during detachment stays open under its new binding. Once the proxy has started closing a source it rejects a concurrent attempt to reclaim it. Avoid sharing ownership between proxies.

```kotlin
val bindable = bindableMutableSignalOf<Int>()

val source = mutableSignalOf(10)
bindable.bindTo(source)
println(bindable.value) // 10

// Write through the bindable signal
bindable.value = 20
println(source.value) // 20 - changes propagate to source

// Inspection is covariant, writing is invariant.
val view: BindingView<Any> = bindable
println(view.currentSignal()?.value)
// bindableMutableSignalOf<Any>().bindTo(source) would fail to compile.
```

<details>
<summary><strong>Factory Functions, Ownership Mode & Circular Binding Detection</strong></summary>

Works the same as `BindableSignal`, but for `MutableSignal` sources:

```kotlin
// Create with initial value
val withValue = bindableMutableSignalOf(initialValue = "Hello")

// Create with initial mutable signal binding
val withSignal = bindableMutableSignalOf(initialSignal = mutableSignalOf(42))

// Ownership mode
val owned = bindableMutableSignalOf<Int>(takeOwnership = true)

// Circular detection
val a = bindableMutableSignalOf(1)
val b = bindableMutableSignalOf(2)
a.bindTo(b)
b.bindTo(a) // Throws IllegalStateException: "Circular binding detected"
```

</details>

## Operators

The [operator index](OPERATORS.md) links each Kotlin and Java type to its implementation and tests. All imports stay in the same Kotlin package. Java callers can continue to use the common `SignalExtensions` facade.

```kotlin
import io.github.fenrur.signal.operators.*
```

### Transformation

| Operator | Description |
|----------|-------------|
| `map { }` | Transform values |
| `bimap(forward, reverse)` | Bidirectional transform for `MutableSignal` |
| `mapToString()` | Convert to string representation |
| `mapNotNull { }` | Map and filter nulls |
| `scan(initial) { acc, value -> }` | Accumulate values over time |
| `runningReduce { acc, value -> }` | Accumulate starting from current value |
| `pairwise()` | Emit pairs of consecutive values `(previous, current)` |
| `flatten()` | Flatten `Signal<Signal<T>>` to `Signal<T>` |
| `flatMap { }` / `switchMap { }` | Map to signal and flatten |

```kotlin
val count = mutableSignalOf(1)

// Transform values
val doubled = count.map { it * 2 }

// Bidirectional transform (read and write through a lens)
val stringSignal = mutableSignalOf("42")
val intSignal = stringSignal.bimap(
    forward = { it.toInt() },
    reverse = { it.toString() }
)
println(intSignal.value)  // 42
intSignal.value = 100
println(stringSignal.value) // "100"

// Accumulate
val sum = count.scan(0) { acc, value -> acc + value }

// Track changes
val changes = count.pairwise() // Pair(oldValue, newValue)
```

`flatten`, `flatMap` and `switchMap` keep the previous subscription until a new connection succeeds. If a selector throws or a new connection fails, the previous subscription stays active while observers receive the failure. The next read or invalidation retries the connection. A successful retry also updates existing observers, even when the new source is constant. When selectors form a cycle, the signal reports a failure and watches independent selectors for a change that breaks the cycle.

`bimap` preserves the original representation when `update` leaves the projection equal. For example, a rejected `updateIf` on the integer view of `"001"` keeps `"001"`. Assigning `view.value = 1` explicitly runs the reverse conversion. A failed conversion throws to the writer immediately and reaches subscribers through the normal batch queue. A successful write can recover the view even if the source stays equal. Each view reports failures from its own conversions. If a nested view rejects an update, the parent and sibling views stay usable. Exceptions thrown by the caller's update function propagate to the caller.

`scan`, `runningReduce` and `pairwise` operate on observed state changes. For a sum seeded with zero and a source that changes from 1 to 2 to 3, an active subscriber sees 1, 3 and 6. With no observers or reads between writes, the next read returns 4. An active accumulator records each separate write made from another listener, including through a projection. Delivery waits until the current callback returns. An explicit batch or concurrent writes can coalesce updates.

### Filtering

| Operator | Description |
|----------|-------------|
| `filter { }` | Keep the initial seed, then the last value matching the predicate |
| `filterNotNull()` | Filter out null values |
| `filterIsInstance<T>()` | Filter by type |
| `distinctUntilChangedBy { }` | Only emit when key changes |
| `distinctUntilChanged()` | No-op (signals are already distinct) |

```kotlin
val items = mutableSignalOf<Any?>("initial")

val nonNull = items.filterNotNull()
val strings = items.filterIsInstance<String>()
items.value = 42
check(nonNull.value == 42)
check(strings.value == "initial")
```

`filterIsInstance<List<String>>()` checks the container type. Validate the elements of untyped input separately. Filtering can retain the initial or last accepted value. Closing a projection stops notifications but a later read can still reflect changes. Model loss of access explicitly, and check authorization when using the data.

### Combination

| Operator | Description |
|----------|-------------|
| `combine(a, b) { }` | Combine 2-6 signals |
| `zip(a, b)` | Combine into Pair |
| `zip(a, b, c)` | Combine into Triple |
| `withLatestFrom(other) { }` | Sample the latest secondary when the primary result changes |
| `combineAll(...)` | Combine multiple signals into List |
| `List<Signal<T>>.combineAll()` | Extension for list of signals |

```kotlin
val a = mutableSignalOf(1)
val b = mutableSignalOf(2)
val c = mutableSignalOf(3)

// Combine with transform
val sum = combine(a, b, c) { x, y, z -> x + y + z }

// Combine into tuple
val pair = zip(a, b) // Signal<Pair<Int, Int>>
val triple = zip(a, b, c) // Signal<Triple<Int, Int, Int>>

// Sample latest
val sampled = a.withLatestFrom(b) { x, y -> x + y }
```

`withLatestFrom` samples both values for explicit reads, projections and new subscribers. Only a change in the primary's observable result triggers notifications. A secondary update alone, an equal-valued rebind or a primary round trip from 1 to 2 and back to 1 in one batch leaves existing subscribers untouched. This also applies when the primary is another `withLatestFrom` and only its secondary changes. A subscription inside a batch sees the current sample immediately. When the primary finishes at a different value, the notification samples both final inputs.

For example, with addition and inputs `1` and `10`, an existing subscriber sees `11`. During a batch the primary becomes `2`, a second subscriber sees `12`, the secondary becomes `20`, and the primary returns to `1`. Only the second subscriber receives `21` at batch end. This also applies through a projection, when the primary switches bindings and when a Reactive Streams subscriber makes its first request. For nested samplers, each observer tracks the primary it saw at each level. Subscribing a second observer cannot change what the first receives.

### Boolean

| Operator | Description |
|----------|-------------|
| `not()` | Negate |
| `and(other)` | Logical AND |
| `or(other)` | Logical OR |
| `xor(other)` | Logical XOR |
| `allOf(...)` | True if all signals are true |
| `anyOf(...)` | True if any signal is true |
| `noneOf(...)` | True if no signal is true |

```kotlin
val isLoading = mutableSignalOf(true)
val hasError = mutableSignalOf(false)

val isReady = isLoading.not().and(hasError.not())
val showSpinner = allOf(isLoading, hasError.not())
```

`isReady.ifElse(quantity, 0)` tracks `quantity` while ready and returns zero otherwise. Either branch can be a fixed value or a signal. To choose a signal object as data, use `map` explicitly.

### Numeric

| Operator | Description |
|----------|-------------|
| `+`, `-`, `*`, `/`, `%` | Arithmetic operators |
| `coerceIn(min, max)` | Clamp to range |
| `coerceAtLeast(min)` | Ensure minimum |
| `coerceAtMost(max)` | Ensure maximum |

```kotlin
val a = mutableSignalOf(10)
val b = mutableSignalOf(3)

val sum = a + b      // Signal<Int> = 13
val diff = a - b     // Signal<Int> = 7
val product = a * b  // Signal<Int> = 30
val quotient = a / b // Signal<Int> = 3
val remainder = a % b // Signal<Int> = 1

val clamped = a.coerceIn(mutableSignalOf(0), mutableSignalOf(5)) // 5
```

Numeric operators accept both fixed values and signals of the same type. The [numeric reference](OPERATORS.md#numbers-and-booleans) explains small integer promotion and unsigned arithmetic.

### Comparison

| Operator | Description |
|----------|-------------|
| `gt(other)` / `gte(other)` | Greater than / greater than or equal to |
| `lt(other)` / `lte(other)` | Less than / less than or equal to |
| `eq(other)` | Equal |
| `neq(other)` | Not equal |

```kotlin
val age = mutableSignalOf(25)
val limit = mutableSignalOf(18)

val isAdult = age gt limit  // Signal<Boolean> = true
val isMinor = age lt limit  // Signal<Boolean> = false
```

### String

| Operator | Description |
|----------|-------------|
| `+` | Concatenate |
| `isEmpty()` / `isNotEmpty()` | Check empty |
| `isBlank()` / `isNotBlank()` | Check blank |
| `length()` | Get length |
| `trim()` | Trim whitespace |
| `uppercase()` / `lowercase()` | Case conversion |

```kotlin
val name = mutableSignalOf("  John  ")

val trimmed = name.trim()           // "John"
val upper = name.uppercase()        // "  JOHN  "
val length = name.length()          // 8
val valid = name.trim().isNotEmpty() // true
```

### Collections

| Operator | Description |
|----------|-------------|
| `size()` / `isEmpty()` / `isNotEmpty()` | Size checks |
| `firstOrNull()` / `lastOrNull()` / `getOrNull(index)` | Element access |
| `contains(element)` | Membership check |
| `filterList { }` / `mapList { }` / `flatMapList { }` | Transform elements |
| `sorted()` / `sortedDescending()` / `sortedBy { }` | Sorting |
| `reversed()` / `take(n)` / `drop(n)` / `distinct()` | Slicing |
| `joinToString()` | Join to string |
| `groupBy { }` / `sumOf { }` / `fold(initial) { }` | Group and aggregate iterables |
| `union` / `intersect` / `subtract` | Combine sets |
| `map[key]` / `containsKey(key)` / `mapValues { }` | Observe map entries |
| `orEmpty()` | Use an empty collection for a missing value |

```kotlin
val items = mutableSignalOf(listOf(3, 1, 4, 1, 5))

val count = items.size()                    // 5
val first = items.firstOrNull()             // 3
val sorted = items.sorted()                 // [1, 1, 3, 4, 5]
val unique = items.distinct()               // [3, 1, 4, 5]
val doubled = items.mapList { it * 2 }      // [6, 2, 8, 2, 10]
val csv = items.joinToString(", ")          // "3, 1, 4, 1, 5"
```

Both operands can be reactive. The following example tracks changes to the set of members and to the selected key.

```kotlin
val members = mutableSignalOf(setOf("Alice", "Bob"))
val available = mutableSignalOf(setOf("Bob", "Cara"))
val online = members intersect available
val scores = mutableSignalOf(mapOf("Alice" to 10, "Bob" to 20))
val selected = mutableSignalOf("Bob")
val score = scores[selected].orDefault(0)

members.add("Cara")
selected.value = "Alice"
check(online.value == setOf("Bob", "Cara"))
check(score.value == 10)
```

See the [collection files and tests](OPERATORS.md#collections-and-sequences) for indexed edits, sequences and operations shared by lists and sets.

### Utility

| Operator | Description |
|----------|-------------|
| `orDefault(value)` / `orDefault(signal)` | Default for null |
| `onEach { }` / `tap { }` | Side effect |
| `log(prefix) { format }` | Print an explicitly formatted diagnostic |
| `isPresent()` / `isAbsent()` | Null checks |

```kotlin
val name = mutableSignalOf<String?>(null)

val displayName = name.orDefault("Anonymous")
val hasName = name.isPresent()

val debugged = name.log("Name changed") { if (it == null) "unset" else "present" }
```

With a signal as fallback, `orDefault` and `orElse` read and observe it only while the primary is null or the Java `Optional` is empty. A present value releases the fallback subscription. An error in the unused branch cannot hide that value.

Built-in `toString()` methods show only metadata. The plain `log(prefix)` overload prints the value immediately at construction and on changes. Use a formatter to omit sensitive data. Both overloads escape control characters and truncate long fields (128 characters for the prefix, 1,024 for the value, plus an ellipsis). Closing an `onEach`, `tap` or `log` signal stops new actions, including on later reads through another operator.

### MutableSignal Modifiers

| Operator | Description |
|----------|-------------|
| `toggle()` | Toggle boolean |
| `increment(by)` / `decrement(by)` | Increment/decrement number |
| `append(suffix)` / `prepend(prefix)` / `clear()` | String mutations |
| `add(element)` / `addAll(elements)` / `remove(element)` / `removeAt(index)` / `clearList()` | List mutations |
| `clear()` | Clear a collection or map |
| `add(element)` / `toggle(element)` / `clearSet()` | Set mutations |
| `put(key, value)` / `remove(key)` / `clearMap()` | Map mutations |

```kotlin
val isEnabled = mutableSignalOf(false)
isEnabled.toggle() // true

val count = mutableSignalOf(0)
count.increment()    // 1
count.increment(5)   // 6
count.decrement()    // 5

val items = mutableSignalOf(listOf(1, 2, 3))
items.add(4)         // [1, 2, 3, 4]
items.remove(2)      // [1, 3, 4]
items.clearList()    // []

val cache = mutableSignalOf(mapOf<String, Int>())
cache.put("a", 1)    // {a=1}
cache.remove("a")    // {}
```

## Batching

`batch` defers change notifications until the outermost batch completes. Multiple writes to the same signal share one pending notification. A subscription created inside the block still receives its initial value immediately.

The queue is shared. Overlapping batches can delay each other's notifications. Writes take effect immediately, so explicit reads inside the block see the current state. The block does not provide transaction isolation or rollback. Pending updates are flushed even if the block throws. The original exception remains the cause reported to the caller. An unexpected flush failure is attached as a suppressed exception.

```kotlin
val firstName = mutableSignalOf("John")
val lastName = mutableSignalOf("Doe")
val fullName = combine(firstName, lastName) { first, last -> "$first $last" }

val emissions = mutableListOf<String>()
fullName.subscribe { result ->
    result.onSuccess { emissions.add(it) }
}
// emissions = ["John Doe"]

// Without batch: each update triggers a notification
firstName.value = "Jane"  // emissions = ["John Doe", "Jane Doe"]
lastName.value = "Smith"  // emissions = ["John Doe", "Jane Doe", "Jane Smith"]

// With batch: only one notification at the end
batch {
    firstName.value = "Bob"
    lastName.value = "Wilson"
}
// emissions = ["John Doe", "Jane Doe", "Jane Smith", "Bob Wilson"]
// Note: "Bob Doe" was never emitted!
```

<details>
<summary><strong>Nested Batches & Return Values</strong></summary>

Batches can be nested. Only the outermost batch triggers notifications:

```kotlin
batch {
    firstName.value = "Alice"
    batch {
        lastName.value = "Johnson"
        // No notification yet
    }
    // Still no notification
}
// Now subscribers are notified with "Alice Johnson"
```

`batch { }` returns the result of the block:

```kotlin
val result = batch {
    firstName.value = "New"
    lastName.value = "Name"
    "Operation completed"
}
println(result) // "Operation completed"
```

</details>

**Use cases:** form submissions, state resets, complex calculations, performance optimization of derived signals.

## Glitch-Free Semantics

Writes mark dependent signals for validation. A read samples each shared input once, evaluates its dependents and checks the versions before publishing a result. In a diamond, both branches use the same source revision. Equal results suppress duplicate callbacks. A transformation error is delivered as `Result.failure` and a later successful input can recover. If application equality throws during notification filtering, the library forwards the revision because it cannot establish that the values are equal.

If a newly selected inner signal refuses a subscription during propagation, `flatten` reports the failure to its observers, including downstream projections and samplers. A read can retry the connection. Selecting a working source delivers recovery even if its value equals the last successful value. When a selection creates a cycle, changing the selector or rebinding a proxy on that path can restore notifications without an explicit read.

```kotlin
val source = mutableSignalOf(1)
val doubled = source.map { it * 2 }
val tripled = source.map { it * 3 }
val sum = combine(doubled, tripled) { d, t -> d + t }

val emissions = mutableListOf<Int>()
sum.subscribe { it.onSuccess { v -> emissions.add(v) } }
// emissions = [5] (2 + 3)

source.value = 2
// emissions = [5, 10] (4 + 6)
// Note: [5, 7] or [5, 8] never appears (no glitch)
```

## Integrations

### Kotlin Coroutines Flow

Convert between Signal and Kotlin Flow (all platforms):

```kotlin
// The runtime dependency is transitive. Declare it directly to use its types at compile time.
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
```

```kotlin
// Signal -> Flow
val signal = mutableSignalOf(0)
val flow: Flow<Int> = signal.asFlow()
val results: Flow<Result<Int>> = signal.asResultFlow()

// StateFlow -> read-only Signal
val stateFlow: StateFlow<Int> = MutableStateFlow(0)
val readOnly: Signal<Int> = stateFlow.asSignal(scope)

// MutableStateFlow -> MutableSignal (bidirectional sync)
val mutableStateFlow = MutableStateFlow(100)
val mutableSignal: MutableSignal<Int> = mutableStateFlow.asSignal(scope)

// Changes from either side are synchronized:
mutableSignal.value = 200       // Updates mutableStateFlow
mutableStateFlow.value = 300    // Notifies signal subscribers
```

Both flows represent current state. By default they keep up to 64 pending results and discard the oldest on overflow, so a slow collector catches up to the latest state without blocking writers. `asFlow()` terminates on failure. `asResultFlow()` keeps collecting after a failure and can replace intermediate failures just like intermediate values.

Closing a built-in signal lets buffered values drain and completes the flow. Third-party signals can implement `CloseObservable` to provide the same behavior. For sources without a close notification, cancel the collection explicitly. Cancellation unregisters the observer.

A StateFlow adapter collects while it has observers. Reading the adapter can publish an external change before the collector resumes. If the flow returns to its original state before collection resumes, observers that saw the intermediate state also receive the return. After `close()` the adapter retains its last published value and stops collecting.

### Reactive Streams (JVM only)

```kotlin
// Add Reactive Streams as a dependency (not included transitively)
implementation("org.reactivestreams:reactive-streams:1.0.4")
```

```kotlin
// Signal -> Publisher
val publisher: Publisher<Int> = mutableSignalOf(0).asReactiveStreamsPublisher()

// Publisher -> Signal
val signal: Signal<Int> = publisher.asSignal(initial = 0)
```

The first positive request samples the current state, including changes visible before a batch ends or a StateFlow collector resumes. A request inside `onSubscribe` samples at the time of the request and defers delivery until the callback returns. A signal still waiting for its first item keeps the credit until that item arrives. Later changes without demand are dropped. Nulls and failures terminate the subscription. The publisher checks closure at subscription and on subsequent requests.

Each subscription buffers up to 256 waiting values while a callback is busy. At capacity, a newer value with demand replaces the last waiting value. The first 255 keep their order and the replacement uses the reserved credit. This bounds retained references even with unlimited demand. Use a separate event log if every intermediate state must survive a slow consumer.

Cancellation discards queued values and a pending terminal callback. An in-flight callback can finish. Invalid demand terminates with `IllegalArgumentException`. A throwing third-party unsubscribe cannot replace that error or escape from `request` or `cancel`.

### Java Flow (JVM only)

```kotlin
// JDK Flow.Publisher -> Signal
val signal = jdkPublisher.asJdkPublisher(initial = 0)
```

Java callers can use `JdkSignals` to observe values and failures without unpacking Kotlin `Result`. The handle is an `AutoCloseable`. Its `close()` detaches the listener. `JdkSignals` can be inspected with reflection without the optional Reactive Streams JAR. The legacy `SignalsJvm` facade still exposes both protocols for binary compatibility.

```java
Signal<Integer> signal = JdkSignals.fromPublisher(jdkPublisher, 0);
try (var subscription = JdkSignals.subscribe(signal, System.out::println, Throwable::printStackTrace)) {
    // Keep the handle open while observing the publisher.
}
```

### Reading publisher-backed signals

Name the argument when passing a single integer to a numeric publisher. Kotlin diagnoses a positional argument that could refer to the initial value or to demand. For example, `publisher.asSignal(initial = 42L)` supplies a value, while `publisher.asSignal(request = 42L)` requests 42 items when connected. The same names work for `jdkPublisher.asJdkPublisher(initial = 42)` and `jdkPublisher.asJdkPublisher(request = 42L)`.

Both `asJdkPublisher` and Reactive Streams `asSignal` connect lazily. Supply `initial` for immediate reads or eager operators such as `map`. Without it, subscribe directly to start the publisher. The initial callback can be deferred until the first item or a terminal failure, including when a Kotlin object delegates `Signal` to the adapter. Reading before its first item raises `IllegalStateException`. Completion preserves the last value, including an explicit initial value. Empty completion without an initial value delivers a terminal `NoSuchElementException` to current and future subscribers and throws the same error on read. No new upstream connection is made. As with other terminal errors, explicit `close()` releases observers.

Use the typed factories `withInitial` and `withoutInitial`, or the extensions above. A nullable publisher can use `initial = null`. The legacy JVM constructors accepting `initial` and `hasInitial` are deprecated. They reject `null` with `hasInitial = true` because type erasure prevents checking whether that constructor call was nullable.

If a listener throws on first delivery it is detached. An immediate exception propagates from `subscribe`. A delayed first exception is isolated from other subscribers, and the last removal releases the upstream connection. Listener failures on later deliveries leave the subscription active. A custom facade should preserve the original exception while waiting for the first item, either directly or in the cause chain of an `IllegalStateException`. Incoming `onNext(null)` fails the connection, even if an explicit nullable initial value is valid.

## Thread Safety

Use `update { it + 1 }` for atomic read-modify-write operations. Keep transforms pure because a concurrent write can cause a retry. Use `onEach` for side effects. It runs once for the initial value and each changed value observed by that operator. Each subscription serializes callbacks, and the delivering thread may vary. Concurrent writes can coalesce into the latest result. Separate `.value` reads are independent. Use `combine` for related inputs.

JVM listener lists and stream adapters use synchronization. No lock-free guarantee is made. Cancellation and `close()` release subscriptions, but a callback already in progress may finish. Protect mutable objects stored inside a signal separately.

Delivery is shared across graphs. A blocking callback can delay independent observers, and a callback can run on a thread carrying a different request's `ThreadLocal` values. Pass request identity explicitly, check access in the consumer and dispatch blocking work to an appropriate executor.

## Contributing

Use JDK 17. Run the JVM tests, binary API check and Kotlin compilation checks together.

```sh
./gradlew --dependency-verification strict jvmTest jvmApiCheck checkBindingTypes checkSignalClient checkJavaClient
```

`checkBindingTypes` compiles [a Kotlin client](src/compileTest/Bindings.kt) against the JVM JAR and checks the expected diagnostics for mutable bindings, ambiguous positional calls and nullable adapter arguments. `checkSignalClient` verifies the [operator catalogue](OPERATORS.md) against the source files and runs its example and [a separately compiled JVM 17 consumer](src/compileTest/Client.kt). The client exercises inline functions, overload selection and nullable initial values. Review any intended binary changes before updating [the JVM API baseline](api/signal.api) with `./gradlew jvmApiDump`. The [operator matrices](src/commonTest/kotlin/io/github/fenrur/signal/operators/ArithmeticContractMatrixTest.kt) and [Java client](src/jvmTest/java/io/github/fenrur/signal/operators/JavaInteropTest.java) check behavior and source compatibility.

`checkJavaClient` runs [a separate Java consumer](src/compileTest/JavaClient.java) without Reactive Streams. To exercise binary compatibility, run `./gradlew compileSignalClient` in the earlier checkout, then `./gradlew checkSignalClient -PpreviousClientDir=/path/to/earlier/build/compileTest/client` in the new checkout. This runs the earlier bytecode against the new JAR without recompiling inline calls.

The macOS CI job compares [the KLib baseline](api/signal.klib.api) across all nine non-JVM targets with `./gradlew klibApiCheck -PstrictKlibValidation=true`. For intentional API additions, run `./gradlew apiDump` on macOS, inspect both diffs and rerun `apiCheck`.

For new API, expose interfaces and factories from `io.github.fenrur.signal` and keep implementation types internal. Existing `impl` signatures remain in the binary baseline for compatibility. Migrate callers to factories before a future major release removes deprecated constructors. Keep graph primitives behind the public `batch` function. Its inline body embeds calls to `SignalGraph.startBatch()` and `endBatch()` in compiled clients. Preserve both entry points.

### Releasing

Publish a stable GitHub release from a protected tag such as `v4.0.0` on a commit from `main`. Creating a tag alone does not start publication. The release workflow runs CI, checks the tag and Maven version and publishes automatically after verification. The Gradle check uses the effective version, including any `VERSION` override. To test the check locally without signing or publishing, run

```sh
GITHUB_REF_NAME=v4.0.0 GITHUB_REF=refs/tags/v4.0.0 ./gradlew checkReleaseVersion
```

Protect `main` against force pushes and deletion. Protect release tags matching `v*` against updates and deletion. In the GitHub environment `maven-central`, select deployment tags matching `v*` only, with no required reviewers or wait timer. The workflow checks that the environment has custom deployment rules. GitHub enforces the tag policy when the publication job starts.

The workflow uses `SIGNING_KEY` (base64-encoded armored private key), `SIGNING_KEY_ID`, `SIGNING_PASSWORD`, `MAVEN_CENTRAL_USERNAME` and `MAVEN_CENTRAL_PASSWORD`. Existing repository secrets work. To restrict them to releases, set them directly in the environment and remove the repository copies once verified.

The macOS builder uses `-PstageRelease=true publishAllPublicationsToStagingRepository` to prepare unsigned files in `build/staging` without publishing credentials. A fresh Ubuntu runner verifies the SHA-256 manifest, signs with a temporary in-memory GnuPG keyring and submits the bundle to Maven Central. Each secret is limited to the step that uses it. Check the deployment ID in the Central Portal before retrying an interrupted upload.

Dependency checksums live in `gradle/verification-metadata.xml`. After a dependency update, run `./gradlew --write-verification-metadata sha256 jvmTest jvmApiCheck checkBindingTypes kotlinNodeJsSetup kotlinYarnSetup dokkaGenerate` and the affected target tasks on their host platforms. Verify new checksums independently against the upstream artifacts, review the diff and rerun the tasks in strict mode. When upgrading Gradle, update the wrapper scripts, JAR and distribution checksum together.

Contributions are welcome! Please feel free to submit a [Pull Request](https://github.com/Fenrur/Signal/pulls).

## License

```
MIT License

Copyright (c) 2026 Livio TINNIRELLO
```

See [LICENSE](LICENSE) for full details.
