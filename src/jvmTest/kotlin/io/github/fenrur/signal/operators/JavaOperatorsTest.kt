package io.github.fenrur.signal.operators

import io.github.fenrur.signal.*
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.net.URI
import java.nio.file.Path
import java.time.*
import java.util.Optional
import java.util.UUID
import kotlin.test.*

class JavaOperatorsTest {
    @Test fun roundingAtPositiveAndNegativeHalfwayValues() {
        val values = listOf("1.5", "2.5", "-1.5", "-2.5", "0.5", "0.0").map { BigDecimal(it) }
        verifySeries(values, { it.setScale(0, RoundingMode.HALF_EVEN) },
            { it.setScale(0, RoundingMode.HALF_EVEN) })
        verifySeries(values, { it.divide(signalOf(BigDecimal.TEN), 1, RoundingMode.HALF_UP) },
            { it.divide(BigDecimal.TEN, 1, RoundingMode.HALF_UP) })
    }

    @Test fun shiftsCanCrossWordAndSignBoundaries() {
        val number = BigInteger.ONE.shiftLeft(130).negate().add(BigInteger.ONE)
        val amounts = listOf(0, -1, 63, 64, 130, -140, 0)
        verifySeries(amounts, { signalOf(number) shl it }, { number.shiftLeft(it) })
        verifySeries(amounts, { signalOf(number) shr it }, { number.shiftRight(it) })
    }

    @Test fun emptyOptionalAndChangingFallback() {
        val source = mutableSignalOf(Optional.empty<Int>())
        val fallback = mutableSignalOf(4)
        val display = source.orElse(fallback)
        val seen = mutableListOf<Int>()
        val cancel = display.subscribe { seen.add(it.getOrThrow()) }
        source.value = Optional.of(3)
        fallback.value = 12
        source.value = Optional.empty()
        cancel()
        assertEquals(listOf(4, 3, 12), seen)
    }

    @Test fun leapDayAndMonthEnd() {
        val dates = listOf("2024-01-31", "2024-02-29", "2025-01-31", "2025-02-28").map { LocalDate.parse(it) }
        verifySeries(dates, { it + signalOf(Period.ofMonths(1)) }, { it.plusMonths(1) })
        verifySeries(dates, { it.lengthOfMonth() }, { it.lengthOfMonth() })
    }

    @Test fun midnightAndNegativeOffsets() {
        val times = listOf(LocalTime.MAX, LocalTime.MIDNIGHT, LocalTime.NOON)
        val day = LocalDate.of(2024, 2, 29)
        verifySeries(times, { it.plusMinutes(signalOf(1L)) }, { it.plusMinutes(1L) })
        verifySeries(times, { it.durationUntil(signalOf(LocalTime.MIDNIGHT)) },
            { Duration.between(it, LocalTime.MIDNIGHT) })
        val offset = ZoneOffset.ofHoursMinutes(-3, -30)
        verifySeries(times.map { it.atDate(day) }, { it.toInstant(signalOf(offset)) }, { it.toInstant(offset) })
    }

    @Test fun elapsedTimeAndLocalTimeDivergeAcrossDst() {
        val paris = ZoneId.of("Europe/Paris")
        val values = listOf("2024-03-30T12:00", "2024-10-26T12:00", "2024-12-01T12:00")
            .map { LocalDateTime.parse(it).atZone(paris) }
        verifySeries(values, { it.durationUntil(it + Period.ofDays(1)) },
            { Duration.between(it, it.plusDays(1)) })
        verifySeries(values, { it.withZoneSameInstant(signalOf<ZoneId>(ZoneOffset.UTC)).toInstant() },
            { it.toInstant() })
    }

    @Test fun fractionalValuesJustBeforeEpoch() {
        val values = listOf(Instant.EPOCH, Instant.EPOCH.minusNanos(1), Instant.EPOCH.minusMillis(1), Instant.EPOCH.plusMillis(2))
        verifySeries(values, { it.toEpochMilli() }, { it.toEpochMilli() })
        verifySeries(values, { it.durationUntil(signalOf(Instant.EPOCH)) }, { Duration.between(it, Instant.EPOCH) })
        verifySeries(values.map { Duration.between(Instant.EPOCH, it) }, { it.toMillis() }, { it.toMillis() })
    }

    @Test fun periodWithMixedSigns() {
        val values = listOf(Period.ZERO, Period.of(1, -12, 0), Period.of(-1, 16, -3), Period.ofDays(5))
        verifySeries(values, { it.normalized() }, { it.normalized() })
        verifySeries(values, { it.toTotalMonths() }, { it.toTotalMonths() })
    }

    @Test fun uuidVersionErrorRecoversAtTheSameTimestamp() {
        val v1 = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
        val source = mutableSignalOf(v1)
        val stamp = source.timestamp()
        val seen = mutableListOf<Result<Long>>()
        val cancel = stamp.subscribe { seen.add(it) }
        source.value = UUID(0L, 0L)
        assertFailsWith<UnsupportedOperationException> { stamp.value }
        source.value = v1
        cancel()
        assertEquals(listOf(v1.timestamp(), null, v1.timestamp()), seen.map { it.getOrNull() })
        assertIs<UnsupportedOperationException>(seen[1].exceptionOrNull())
    }

    @Test fun opaqueAndHierarchicalUriComponents() {
        val values = listOf(URI("urn:example:item"), URI("a%20b/c"), URI("file:/tmp/%CE%BB"))
        verifySeries(values, { it.path() }, { it.path })
        verifySeries(values, { it.rawPath() }, { it.rawPath })
        verifySeries(values, { it.host() }, { it.host })
    }

    @Test fun relativePathsRoundTripWithoutFileAccess() {
        val paths = listOf(Path.of("a/./b"), Path.of("a/../b"), Path.of(""), Path.of("a/b"))
        verifySeries(paths, { it.normalize() }, { it.normalize() })
        verifySeries(paths, { it.parent() }, { it.parent })
        verifySeries(paths, { signalOf(Path.of("a")).relativize(it) }, { Path.of("a").relativize(it) })
    }

    @Test fun formattedLogRecordsInitialAndFinalBatchValueAndStopsOnClose() {
        val source = mutableSignalOf(3)
        val formatted = mutableListOf<Int>()
        val output = source.log("quantity") { n -> formatted.add(n); "n=$n" }
        val seen = mutableListOf<Int>()
        val cancel = output.subscribe { seen.add(it.getOrThrow()) }
        batch { source.value = 4; source.value = 5 }
        output.close()
        source.value = 6
        cancel()
        assertEquals(listOf(3, 5), formatted)
        assertEquals(formatted, seen)
    }
}
