package com.niallmccarra.copperfjord.service;

import com.niallmccarra.copperfjord.exceptions.ConflictingReadingException;
import com.niallmccarra.copperfjord.exceptions.InvalidReadingException;
import com.niallmccarra.copperfjord.exceptions.SensorNotFoundException;
import com.niallmccarra.copperfjord.model.Durations;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.reading.IngestResult;
import com.niallmccarra.copperfjord.model.reading.MetricReading;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Stores the metric values a sensor reported at one moment. The business rules live here and in the
 * domain, so they apply to every way readings arrive (HTTP, fixtures, a future queue).
 */
public class ReadingIngestionService {

  private final SensorRepository sensors;
  private final ReadingRepository readings;
  private final Clock clock;
  private final Limits limits;

  public ReadingIngestionService(
      SensorRepository sensors, ReadingRepository readings, Clock clock, Limits limits) {
    this.sensors = sensors;
    this.readings = readings;
    this.clock = clock;
    this.limits = limits;
  }

  /**
   * Validates and stores the readings together: either all are stored or none is. Readings already
   * stored for the same sensor, metric and time are counted as duplicates, not stored again, so a
   * sensor can safely retry.
   *
   * @return how many readings were stored, and how many were duplicates
   * @throws SensorNotFoundException if the sensor isn't registered
   * @throws InvalidReadingException if there are no metrics, the time is further ahead of server
   *     time than the clock skew allows or older than the maximum age, or a value is outside its
   *     metric's valid range
   * @throws ConflictingReadingException if a metric is already stored for this sensor and time with
   *     a different value; then nothing is stored
   */
  public IngestResult ingest(
      SensorId sensorId, Instant recordedAt, Map<MetricType, Double> metrics) {
    if (!sensors.existsById(sensorId)) {
      throw new SensorNotFoundException(sensorId);
    }
    if (metrics.isEmpty()) {
      throw new InvalidReadingException("At least one metric is required");
    }
    checkTime(recordedAt);
    var batch =
        metrics.entrySet().stream()
            .map(metric ->
                new MetricReading(sensorId, metric.getKey(), metric.getValue(), recordedAt))
            .toList();
    int inserted = readings.addAll(batch);
    return new IngestResult(inserted, batch.size() - inserted);
  }

  /**
   * Rejects a time too far ahead of server time, which means the sensor's clock is wrong, or older
   * than the maximum age. The message gives server time, so the sensor's owner can see the error.
   */
  private void checkTime(Instant recordedAt) {
    var now = clock.instant();
    if (recordedAt.isAfter(now.plus(limits.maxClockSkew()))) {
      throw new InvalidReadingException(
          "Reading time %s is more than %s ahead of server time %s; check the sensor's clock"
              .formatted(recordedAt, Durations.describe(limits.maxClockSkew()), now));
    }
    if (recordedAt.isBefore(now.minus(limits.maxReadingAge()))) {
      throw new InvalidReadingException(
          "Reading time %s is more than %s old; server time is %s"
              .formatted(recordedAt, Durations.describe(limits.maxReadingAge()), now));
    }
  }

  /**
   * How far a reading's time may be from server time.
   *
   * @param maxClockSkew how far ahead of server time a reading may be, to allow for sensor clocks
   *     that run fast. Further ahead, the reading is rejected as being in the future.
   * @param maxReadingAge how old a reading may be. Older readings are rejected: they would change
   *     results long since cached, and any rollups computed from them.
   */
  public record Limits(Duration maxClockSkew, Duration maxReadingAge) {

    public Limits {
      Objects.requireNonNull(maxClockSkew, "maxClockSkew");
      Objects.requireNonNull(maxReadingAge, "maxReadingAge");
      if (maxClockSkew.isNegative()) {
        throw new IllegalArgumentException(
            "maxClockSkew can't be negative, was " + Durations.describe(maxClockSkew.abs()));
      }
      if (maxReadingAge.isNegative() || maxReadingAge.isZero()) {
        throw new IllegalArgumentException("maxReadingAge must be positive, was " + maxReadingAge);
      }
    }
  }
}
