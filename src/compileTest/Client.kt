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

    val amount = signalOf(BigDecimal.ONE)
    check((amount + BigDecimal.ONE).value == (amount + amount).value)
    val jdk: Signal<String?> = Flow.Publisher<String?> {}.asJdkPublisher(initial = null)
    val rs: Signal<String?> = Publisher<String?> {}.asSignal(initial = null)
    check(jdk.value == null && rs.value == null)
}
