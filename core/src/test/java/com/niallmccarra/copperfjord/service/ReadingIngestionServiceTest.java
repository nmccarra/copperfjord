package com.niallmccarra.copperfjord.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import com.niallmccarra.copperfjord.exceptions.ConflictingReadingException;
import com.niallmccarra.copperfjord.exceptions.InvalidReadingException;
import com.niallmccarra.copperfjord.exceptions.SensorNotFoundException;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.reading.IngestResult;
import com.niallmccarra.copperfjord.model.reading.MetricReading;
import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class ReadingIngestionServiceTest {

  private static final Instant NOW = Instant.parse("2026-11-28T12:00:00Z");
  private static final ReadingIngestionService.Limits LIMITS =
      new ReadingIngestionService.Limits(Duration.ofMinutes(5), Duration.ofDays(7));

  private final InMemorySensorRepository sensors = new InMemorySensorRepository();
  private final InMemoryReadingRepository readings = new InMemoryReadingRepository();
  private final ReadingIngestionService readingIngestionService =
      new ReadingIngestionService(sensors, readings, Clock.fixed(NOW, ZoneOffset.UTC), LIMITS);

  private SensorId sensorId;

  @BeforeEach
  void registerSensor() {
    sensorId = sensors.add(new NewSensor("Eyre Square", new Coordinates(53.274, -9.049))).id();
  }

  @Test
  void storesOneReadingPerMetric() {
    var result =
        readingIngestionService.ingest(
            sensorId, NOW, Map.of(MetricType.TEMPERATURE, 9.4, MetricType.HUMIDITY, 82.0));

    assertThat(result).isEqualTo(new IngestResult(2, 0));
    assertThat(readings.stored())
        .containsExactlyInAnyOrder(
            new MetricReading(sensorId, MetricType.TEMPERATURE, 9.4, NOW),
            new MetricReading(sensorId, MetricType.HUMIDITY, 82.0, NOW));
  }

  @Test
  void countsReadingsAlreadyStoredAsDuplicates() {
    readingIngestionService.ingest(sensorId, NOW, Map.of(MetricType.TEMPERATURE, 9.4));

    var result =
        readingIngestionService.ingest(
            sensorId, NOW, Map.of(MetricType.TEMPERATURE, 9.4, MetricType.HUMIDITY, 82.0));

    assertThat(result).isEqualTo(new IngestResult(1, 1));
    assertThat(result.anyInserted()).isTrue();
    assertThat(readings.stored()).hasSize(2);
  }

  @Test
  void insertsNothingWhenEveryReadingIsAlreadyStored() {
    var metrics = Map.of(MetricType.TEMPERATURE, 9.4);
    readingIngestionService.ingest(sensorId, NOW, metrics);

    var result = readingIngestionService.ingest(sensorId, NOW, metrics);

    assertThat(result).isEqualTo(new IngestResult(0, 1));
    assertThat(result.anyInserted()).isFalse();
  }

  @Test
  void rejectsADifferentValueForAStoredReadingAndStoresNothingElse() {
    readingIngestionService.ingest(sensorId, NOW, Map.of(MetricType.TEMPERATURE, 9.4));

    assertThatExceptionOfType(ConflictingReadingException.class)
        .isThrownBy(() ->
            readingIngestionService.ingest(
                sensorId, NOW, Map.of(MetricType.TEMPERATURE, 10.1, MetricType.HUMIDITY, 82.0)));
    assertThat(readings.stored())
        .containsExactly(new MetricReading(sensorId, MetricType.TEMPERATURE, 9.4, NOW));
  }

  @Test
  void acceptsATimeExactlyTheMaximumAgeOld() {
    var oldestAllowed = NOW.minus(LIMITS.maxReadingAge());

    readingIngestionService.ingest(sensorId, oldestAllowed, Map.of(MetricType.TEMPERATURE, 9.4));

    assertThat(readings.stored())
        .extracting(MetricReading::recordedAt)
        .containsExactly(oldestAllowed);
  }

  @Test
  void rejectsATimeOlderThanTheMaximumAgeAndStoresNothing() {
    var tooOld = NOW.minus(LIMITS.maxReadingAge()).minusSeconds(1);

    assertThatExceptionOfType(InvalidReadingException.class)
        .isThrownBy(() ->
            readingIngestionService.ingest(sensorId, tooOld, Map.of(MetricType.TEMPERATURE, 9.4)))
        .withMessage(
            "Reading time 2026-11-21T11:59:59Z is more than 7 days old; server time is"
                + " 2026-11-28T12:00:00Z");
    assertThat(readings.stored()).isEmpty();
  }

  @Test
  void rejectsAnUnknownSensorAndStoresNothing() {
    var unknown = new SensorId(999);

    assertThatExceptionOfType(SensorNotFoundException.class)
        .isThrownBy(() ->
            readingIngestionService.ingest(unknown, NOW, Map.of(MetricType.TEMPERATURE, 9.4)));
    assertThat(readings.stored()).isEmpty();
  }

  @Test
  void requiresAtLeastOneMetric() {
    assertThatExceptionOfType(InvalidReadingException.class)
        .isThrownBy(() -> readingIngestionService.ingest(sensorId, NOW, Map.of()))
        .withMessage("At least one metric is required");
  }

  @Test
  void acceptsATimeUpToTheAllowedClockSkewAhead() {
    var latestAllowed = NOW.plus(LIMITS.maxClockSkew());

    readingIngestionService.ingest(sensorId, latestAllowed, Map.of(MetricType.TEMPERATURE, 9.4));

    assertThat(readings.stored()).hasSize(1);
  }

  @Test
  void rejectsATimeBeyondTheAllowedClockSkewAndStoresNothing() {
    var tooLate = NOW.plus(LIMITS.maxClockSkew()).plusSeconds(1);

    assertThatExceptionOfType(InvalidReadingException.class)
        .isThrownBy(() ->
            readingIngestionService.ingest(sensorId, tooLate, Map.of(MetricType.TEMPERATURE, 9.4)))
        .withMessage(
            "Reading time 2026-11-28T12:05:01Z is more than 5 minutes ahead of server time"
                + " 2026-11-28T12:00:00Z; check the sensor's clock");
    assertThat(readings.stored()).isEmpty();
  }

  @Test
  void rejectsTheWholeBatchIfAnyValueIsOutOfRange() {
    assertThatExceptionOfType(InvalidReadingException.class)
        .isThrownBy(() ->
            readingIngestionService.ingest(
                sensorId, NOW, Map.of(MetricType.TEMPERATURE, 9.4, MetricType.HUMIDITY, 140.0)))
        .withMessageContaining("HUMIDITY");
    assertThat(readings.stored()).isEmpty();
  }

  /** The limits validate themselves, so a bad setting fails at startup. */
  @Nested
  class LimitsValidation {

    @Test
    void allowsNoClockSkew() {
      var limits = new ReadingIngestionService.Limits(Duration.ZERO, Duration.ofDays(7));

      assertThat(limits.maxClockSkew()).isZero();
    }

    @Test
    void rejectsANegativeClockSkew() {
      assertThatIllegalArgumentException()
          .isThrownBy(
              () -> new ReadingIngestionService.Limits(Duration.ofMinutes(-5), Duration.ofDays(7)))
          .withMessage("maxClockSkew can't be negative, was 5 minutes");
    }

    @Test
    void rejectsAMaximumAgeThatIsntPositive() {
      assertThatIllegalArgumentException()
          .isThrownBy(
              () -> new ReadingIngestionService.Limits(Duration.ofMinutes(5), Duration.ZERO));
      assertThatIllegalArgumentException()
          .isThrownBy(
              () -> new ReadingIngestionService.Limits(Duration.ofMinutes(5), Duration.ofDays(-1)));
    }

    @Test
    void requiresBothLimits() {
      assertThatNullPointerException()
          .isThrownBy(() -> new ReadingIngestionService.Limits(null, Duration.ofDays(7)));
      assertThatNullPointerException()
          .isThrownBy(() -> new ReadingIngestionService.Limits(Duration.ofMinutes(5), null));
    }
  }
}
