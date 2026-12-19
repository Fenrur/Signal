package io.github.fenrur.signal.operators

import io.github.fenrur.signal.*
import kotlin.test.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds

// Every step checks both the explicit read and the exact callback history.
// A duplicate and a batch round trip verify that equal results stay silent.
internal fun <T, R> verifySeries(
    inputs: List<T>,
    project: (Signal<T>) -> Signal<R>,
    expected: (T) -> R
) {
    val source = mutableSignalOf(inputs.first())
    val output = project(source)
    val emitted = mutableListOf<Result<R>>()
    val wanted = mutableListOf<Result<R>>()
    val stop = output.subscribe { emitted.add(it) }
    try {
        for (next in inputs) {
            val value = Result.success(expected(next))
            if (wanted.lastOrNull() != value) wanted.add(value)
            source.value = next
            assertEquals(value, runCatching { output.value }, "read at $next")
            assertEquals(wanted, emitted, "delivery at $next")
            source.value = next
            batch {
                source.value = inputs.first()
                source.value = next
            }
            assertEquals(wanted, emitted, "round trip at $next")
        }
    } finally {
        stop()
    }
    source.value = inputs.first()
    assertEquals(wanted, emitted, "after unsubscribe")
}

class NumericOperatorsTest {
    private fun <T> wrap(
        last: T,
        first: T,
        up: (MutableSignal<T>) -> Unit,
        down: (MutableSignal<T>) -> Unit
    ) {
        val n = mutableSignalOf(last)
        val seen = mutableListOf<T>()
        val cancel = n.subscribe { seen.add(it.getOrThrow()) }
        up(n)
        assertEquals(first, n.value)
        down(n)
        cancel()
        assertEquals(last, n.value)
        assertEquals(listOf(last, first, last), seen)
    }

    @Test fun signedByteWraps() = wrap(Byte.MAX_VALUE, Byte.MIN_VALUE, { it.increment() }, { it.decrement() })
    @Test fun signedShortWraps() = wrap(Short.MAX_VALUE, Short.MIN_VALUE, { it.increment() }, { it.decrement() })
    @Test fun signedIntWraps() = wrap(Int.MAX_VALUE, Int.MIN_VALUE, { it.increment() }, { it.decrement() })
    @Test fun signedLongWraps() = wrap(Long.MAX_VALUE, Long.MIN_VALUE, { it.increment() }, { it.decrement() })
    @Test fun unsignedByteWraps() = wrap(UByte.MAX_VALUE, UByte.MIN_VALUE, { it.increment() }, { it.decrement() })
    @Test fun unsignedShortWraps() = wrap(UShort.MAX_VALUE, UShort.MIN_VALUE, { it.increment() }, { it.decrement() })
    @Test fun unsignedIntWraps() = wrap(UInt.MAX_VALUE, UInt.MIN_VALUE, { it.increment() }, { it.decrement() })
    @Test fun unsignedLongWraps() = wrap(ULong.MAX_VALUE, ULong.MIN_VALUE, { it.increment() }, { it.decrement() })

    @Test fun floatingSignAndBounds() {
        val floats = listOf(-1f, 0f, -0f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)
        verifySeries(floats, { it.toBits() }, { it.toBits() })
        verifySeries(floats, { it.coerceIn(signalOf(-1f), signalOf(1f)) }, { it.coerceIn(-1f, 1f) })
        val doubles = floats.map { it.toDouble() }
        verifySeries(doubles, { it.toBits() }, { it.toBits() })
        verifySeries(doubles, { it.coerceIn(-1.0, 1.0) }, { it.coerceIn(-1.0, 1.0) })
    }

    @Test fun numberConversionCanCollapseAdjacentInputs() {
        val values = listOf<Number>(1, 257, -128, 128, 0)
        verifySeries(values, { it.toByte() }, { it.toByte() })
        verifySeries(values, { it.toLong() }, { it.toLong() })
    }

    @Test fun exactZeroInfinityAndTinyDurations() {
        val values = listOf(1.seconds, 1.nanoseconds, Duration.ZERO, (-1).nanoseconds, Duration.INFINITE)
        verifySeries(values, { it.inWholeMilliseconds() }, { it.inWholeMilliseconds })
        verifySeries(values, { it / signalOf(1.seconds) }, { it / 1.seconds })
        verifySeries(values, { it.toIsoString() }, { it.toIsoString() })
    }

    @Test fun invalidReactiveBoundsRecoverEvenWhenOutputReturnsToSameNumber() {
        val lo = mutableSignalOf(0)
        val hi = mutableSignalOf(4)
        val clamped = signalOf(7).coerceIn(lo, hi)
        val seen = mutableListOf<Result<Int>>()
        val stop = clamped.subscribe { seen.add(it) }
        lo.value = 9
        assertFailsWith<IllegalArgumentException> { clamped.value }
        lo.value = 2
        stop()
        assertEquals(listOf(4, null, 4), seen.map { it.getOrNull() })
        assertIs<IllegalArgumentException>(seen[1].exceptionOrNull())
    }
}
