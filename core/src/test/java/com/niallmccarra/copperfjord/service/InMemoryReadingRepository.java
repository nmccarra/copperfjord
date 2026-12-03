package com.niallmccarra.copperfjord.service;

import com.niallmccarra.copperfjord.model.MetricReading;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import java.util.ArrayList;
import java.util.List;

/**
 * A {@link ReadingRepository} in memory, for use-case unit tests. Like the database, it skips a
 * reading already stored for the same sensor, metric and time.
 */
class InMemoryReadingRepository implements ReadingRepository {

  private final List<MetricReading> readings = new ArrayList<>();

  @Override
  public int addAll(List<MetricReading> batch) {
    int inserted = 0;
    for (var reading : batch) {
      if (readings.stream().noneMatch(stored -> sameMoment(stored, reading))) {
        readings.add(reading);
        inserted++;
      }
    }
    return inserted;
  }

  List<MetricReading> stored() {
    return List.copyOf(readings);
  }

  private static boolean sameMoment(MetricReading a, MetricReading b) {
    return a.sensorId().equals(b.sensorId())
        && a.type() == b.type()
        && a.recordedAt().equals(b.recordedAt());
  }
}
