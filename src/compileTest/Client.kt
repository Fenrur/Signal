package consumer

import io.github.fenrur.signal.*
import io.github.fenrur.signal.operators.*
import java.math.BigDecimal
import java.util.concurrent.Flow
import org.reactivestreams.Publisher

// Separately compiled against the JAR. Include inline calls and both plain
// and reactive operands, where inference and overload selection matter.
fun main() {
    catalogue.main()
    val source = mutableSignalOf<Any?>(1)
    val selected: Signal<Int> = source.filterIsInstance<Int>()
    batch { source.value = 2 }
    check(selected.value == 2)

    val index = mutableSignalOf(0)
    val items = mutableSignalOf(listOf("tea", "coffee"))
    val first: Signal<String?> = items.getOrNull(0)
    val dynamic: Signal<String?> = items.getOrNull(index)
    val prices = mutableSignalOf(mapOf("tea" to 3, "coffee" to 5))
    val price: Signal<Int?> = prices[items[index]]
    batch {
        prices["coffee"] = 6
        index.value = 1
    }
    check(first.value == "tea" && dynamic.value == "coffee" && price.value == 6)

    val enabled = mutableSignalOf(true)
    val left: Signal<Int> = enabled.ifElse(index, -1)
    val right: Signal<Int> = enabled.ifElse(-1, index)
    index.value = 0
    check(left.value == 0 && right.value == -1)
    enabled.value = false
    check(left.value == -1 && right.value == 0)
    val signals = signalOf(listOf<Signal<Int>>(index))
    check(signals.contains<Signal<Int>>(index).value && signals.indexOf<Signal<Int>>(index).value == 0)

    val readings = signalOf(listOf(1.0, Double.NaN))
    check(readings.minOrNull().value!!.isNaN())
    check(readings.minOfOrNull { it }.value!!.isNaN())

    val amount = signalOf(BigDecimal.ONE)
    check((amount + BigDecimal.ONE).value == (amount + amount).value)
    val jdk: Signal<String?> = Flow.Publisher<String?> {}.asJdkPublisher(initial = null)
    val rs: Signal<String?> = Publisher<String?> {}.asSignal(initial = null)
    check(jdk.value == null && rs.value == null)

    check(!bindableSignalOf<String?>(initialSignal = null).isBound())
    check(!bindableMutableSignalOf<String?>(initialSignal = null).isBound())
    check(bindableSignalOf<String?>(initialValue = null).value == null)
    check(bindableMutableSignalOf<String?>(initialValue = null).value == null)
    val strings = mutableSignalOf("start")
    val bound = bindableMutableSignalOf(initialSignal = strings)
    val stored = bindableMutableSignalOf<Any>(initialValue = strings)
    check(stored.value === strings)
    stored.value = 42
    check(bound.value == "start")
    bound.value = "next"
    check(strings.value == "next")
    check(bindableMutableSignalOf(strings).currentSignal() === strings)

    val ints = Flow.Publisher<Int> {}
    val longs = Publisher<Long> {}
    check(ints.asJdkPublisher(initial = 42).value == 42)
    check(longs.asSignal(initial = 42L).value == 42L)
    check(runCatching { ints.asJdkPublisher(request = 42).value }.isFailure)
    check(runCatching { longs.asSignal(request = 42L).value }.isFailure)
}
