package io.github.fenrur.signal.operators

import io.github.fenrur.signal.*
import java.math.BigDecimal
import java.math.BigInteger
import java.net.URI
import java.nio.file.Path
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.test.*

class RetainedJavaOperatorsTest {
    // Reject a weak fixture before evaluating the operator. Every projection must
    // change at least once on a live instance, both on read and in the listener.
    private class Cases<T>(private vararg val values: T) {
        fun <R> check(project: (Signal<T>) -> Signal<R>, reference: (T) -> R) {
            val inputs = values.toList()
            assertTrue(inputs.map(reference).distinct().size > 1, "The fixture must exercise a transition")
            verifySeries(inputs, project, reference)
        }
    }

    @Test fun decimalComparisonAndScale() {
        val x = Cases(BigDecimal("-1.0"), BigDecimal("0.00"), BigDecimal("1.40"), BigDecimal("1.4"))
        val zero = BigDecimal.ZERO
        x.check({ it gt zero }, { it > zero })
        x.check({ it gte signalOf(zero) }, { it >= zero })
        x.check({ it gte zero }, { it >= zero })
        x.check({ it lt signalOf(zero) }, { it < zero })
        x.check({ it lt zero }, { it < zero })
        x.check({ it lte zero }, { it <= zero })
        x.check({ it.stripTrailingZeros() }, { it.stripTrailingZeros() })
    }

    @Test fun integerComparisonAndBitOperations() {
        val x = Cases(BigInteger.valueOf(-4L), BigInteger.ZERO, BigInteger.valueOf(3L), BigInteger.TEN)
        val zero = BigInteger.ZERO
        val mask = BigInteger.valueOf(7L)
        x.check({ it gt zero }, { it > zero })
        x.check({ it gte signalOf(zero) }, { it >= zero })
        x.check({ it gte zero }, { it >= zero })
        x.check({ it lt signalOf(zero) }, { it < zero })
        x.check({ it lt zero }, { it < zero })
        x.check({ it lte zero }, { it <= zero })
        x.check({ it and signalOf(mask) }, { it.and(mask) })
        x.check({ it and mask }, { it.and(mask) })
        x.check({ it or mask }, { it.or(mask) })
        x.check({ it xor mask }, { it.xor(mask) })
        x.check({ it shl 2 }, { it.shiftLeft(2) })
        x.check({ it shr 2 }, { it.shiftRight(2) })
        x.check({ it.inv() }, { it.not() })
    }

    @Test fun durationUnitsAndArithmetic() {
        val x = Cases(Duration.ofDays(-2), Duration.ZERO, Duration.ofMillis(4), Duration.ofHours(25))
        x.check({ it gt signalOf(Duration.ZERO) }, { it > Duration.ZERO })
        x.check({ it.toDays() }, { it.toDays() })
        x.check({ it.toHours() }, { it.toHours() })
        x.check({ it.toMinutes() }, { it.toMinutes() })
        x.check({ it.toMillis() }, { it.toMillis() })
        x.check({ it * 2L }, { it.multipliedBy(2L) })
        x.check({ it / 2L }, { it.dividedBy(2L) })
    }

    @Test fun instantFields() {
        val x = Cases(Instant.EPOCH.minusNanos(7), Instant.EPOCH, Instant.ofEpochSecond(2, 1_234_567))
        x.check({ it.epochSecond() }, { it.epochSecond })
        x.check({ it.nano() }, { it.nano })
        x.check({ it.toEpochMilli() }, { it.toEpochMilli() })
    }

    @Test fun dateFieldsAndOffsets() {
        val x = Cases(LocalDate.of(2023, 12, 31), LocalDate.of(2024, 1, 1), LocalDate.of(2024, 2, 29))
        x.check({ it.year() }, { it.year })
        x.check({ it.month() }, { it.month })
        x.check({ it.monthValue() }, { it.monthValue })
        x.check({ it.dayOfMonth() }, { it.dayOfMonth })
        x.check({ it.dayOfWeek() }, { it.dayOfWeek })
        x.check({ it.dayOfYear() }, { it.dayOfYear })
        x.check({ it.atStartOfDay() }, { it.atStartOfDay() })
        x.check({ it.plusDays(2L) }, { it.plusDays(2L) })
        x.check({ it.minusDays(2L) }, { it.minusDays(2L) })
    }

    @Test fun localDateTimeFields() {
        val x = Cases(LocalDateTime.of(2024, 2, 29, 23, 59), LocalDateTime.of(2024, 3, 1, 0, 0))
        val format = DateTimeFormatter.ISO_LOCAL_DATE_TIME
        x.check({ it.toLocalDate() }, { it.toLocalDate() })
        x.check({ it.toLocalTime() }, { it.toLocalTime() })
        x.check({ it.format(format) }, { it.format(format) })
        x.check({ it.toInstant(ZoneOffset.UTC) }, { it.toInstant(ZoneOffset.UTC) })
    }

    @Test fun clockFieldsAndOffsets() {
        val x = Cases(LocalTime.MAX, LocalTime.MIN, LocalTime.of(10, 4, 2, 345))
        x.check({ it.hour() }, { it.hour })
        x.check({ it.minute() }, { it.minute })
        x.check({ it.second() }, { it.second })
        x.check({ it.nano() }, { it.nano })
        x.check({ it.toSecondOfDay() }, { it.toSecondOfDay() })
        x.check({ it.toNanoOfDay() }, { it.toNanoOfDay() })
        x.check({ it.plusMinutes(2) }, { it.plusMinutes(2) })
        x.check({ it.minusMinutes(2) }, { it.minusMinutes(2) })
    }

    @Test fun pathRootsAndResolution() {
        val root = Path.of("base").toAbsolutePath().root
        val item = Path.of("item")
        val prefix = Path.of("base")
        val x = Cases(prefix, prefix.resolve(item), root.resolve(item))
        x.check({ it.root() }, { it.root })
        x.check({ it.isAbsolute() }, { it.isAbsolute })
        x.check({ it.resolve("item") }, { it.resolve("item") })
        x.check({ it.resolve(item) }, { it.resolve(item) })
        x.check({ it.startsWith(signalOf(prefix)) }, { it.startsWith(prefix) })
        x.check({ it.endsWith(signalOf(item)) }, { it.endsWith(item) })
        val target = prefix.resolve(item)
        Cases(prefix, target, Path.of("other")).check({ it.relativize(target) }, { it.relativize(target) })
    }

    @Test fun periodFieldsAndArithmetic() {
        val x = Cases(Period.of(1, -3, 5), Period.ZERO, Period.of(-2, 1, 15))
        x.check({ it.years() }, { it.years })
        x.check({ it.months() }, { it.months })
        x.check({ it.days() }, { it.days })
        x.check({ -it }, { it.negated() })
        x.check({ it * 2 }, { it.multipliedBy(2) })
    }

    @Test fun uriFormsAndResolution() {
        val x = Cases(URI("file:/base/"), URI("file:/other/"), URI("file:/base/été/"))
        val child = URI("item")
        val target = URI("file:/base/item")
        x.check({ it.rawPath() }, { it.rawPath })
        x.check({ it.toASCIIString() }, { it.toASCIIString() })
        x.check({ it.resolve("item") }, { it.resolve("item") })
        x.check({ it.resolve(child) }, { it.resolve(child) })
        x.check({ it.relativize(target) }, { it.relativize(target) })
    }

    @Test fun zoneAndOffsetTransitions() {
        val x = Cases(ZonedDateTime.parse("2024-02-29T23:59:00Z"),
            ZonedDateTime.parse("2024-03-01T04:30:00+02:00"), ZonedDateTime.parse("2024-03-02T00:00:00-03:00"))
        val zone: ZoneId = ZoneOffset.UTC
        val format = DateTimeFormatter.ISO_ZONED_DATE_TIME
        val delta = Duration.ofHours(1)
        x.check({ it - signalOf(delta) }, { it.minus(delta) })
        x.check({ it.zone() }, { it.zone })
        x.check({ it.offset() }, { it.offset })
        x.check({ it.toInstant() }, { it.toInstant() })
        x.check({ it.toLocalDateTime() }, { it.toLocalDateTime() })
        x.check({ it.toLocalDate() }, { it.toLocalDate() })
        x.check({ it.toLocalTime() }, { it.toLocalTime() })
        x.check({ it.format(format) }, { it.format(format) })
        x.check({ it.withZoneSameInstant(zone) }, { it.withZoneSameInstant(zone) })
        x.check({ it.withZoneSameLocal(zone) }, { it.withZoneSameLocal(zone) })
    }
}
