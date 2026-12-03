package com.niallmccarra.copperfjord.service;

import com.niallmccarra.copperfjord.model.ConflictingReadingException;
import com.niallmccarra.copperfjord.model.IngestResult;
import com.niallmccarra.copperfjord.model.InvalidReadingException;
import com.niallmccarra.copperfjord.model.MetricReading;
import com.niallmccarra.copperfjord.model.MetricType;
import com.niallmccarra.copperfjord.model.SensorId;
import com.niallmccarra.copperfjord.model.SensorNotFoundException;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/**
 * Stores the metric values a sensor reported at one moment. The business rules live here and in the
 * domain, so they apply to every way readings arrive (HTTP, fixtures, a future queue).
 */
public class IngestReadings {

  /** How far ahead of server time a reading may be, to allow for drift in sensor clocks. */
  public static final Duration MAX_CLOCK_SKEW = Duration.ofMinutes(1);

  private final SensorRepository sensors;
  private final ReadingRepository readings;
  private final Clock clock;

  public IngestReadings(SensorRepository sensors, ReadingRepository readings, Clock clock) {
    this.sensors = sensors;
    this.readings = readings;
    this.clock = clock;
  }

  /**
   * Validates and stores the readings together: either all are stored or none is. Readings already
   * stored for the same sensor, metric and time are counted as duplicates, not stored again, so a
   * sensor can safely retry.
   *
   * @return how many readings were stored, and how many were duplicates
   * @throws SensorNotFoundException if the sensor isn't registered
   * @throws InvalidReadingException if there are no metrics, the time is in the future, or a value
   *     is outside its metric's valid range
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
    var latestAllowed = clock.instant().plus(MAX_CLOCK_SKEW);
    if (recordedAt.isAfter(latestAllowed)) {
      throw new InvalidReadingException("Reading time %s is in the future".formatted(recordedAt));
    }
    var batch =
        metrics.entrySet().stream()
            .map(metric ->
                new MetricReading(sensorId, metric.getKey(), metric.getValue(), recordedAt))
            .toList();
    int inserted = readings.addAll(batch);
    return new IngestResult(inserted, batch.size() - inserted);
  }
}
