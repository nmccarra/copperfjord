package com.niallmccarra.copperfjord.service;

import com.niallmccarra.copperfjord.exceptions.ConflictingReadingException;
import com.niallmccarra.copperfjord.model.reading.MetricReading;
import com.niallmccarra.copperfjord.model.reading.ReadingConflict;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A {@link ReadingRepository} in memory, for use-case unit tests. Like the database, it skips a
 * reading already stored with the same value, and rejects the whole write if one is stored with a
 * different value.
 */
class InMemoryReadingRepository implements ReadingRepository {

  private final List<MetricReading> readings = new ArrayList<>();

  @Override
  public int addAll(List<MetricReading> batch) {
    var added = new ArrayList<MetricReading>();
    var conflicts = new ArrayList<ReadingConflict>();
    for (var reading : batch) {
      var stored = find(readings, reading).or(() -> find(added, reading));
      if (stored.isEmpty()) {
        added.add(reading);
      } else if (Double.compare(stored.get().value(), reading.value()) != 0) {
        conflicts.add(
            new ReadingConflict(
                reading.sensorId(),
                reading.type(),
                reading.recordedAt(),
                stored.get().value(),
                reading.value()));
      }
    }
    if (!conflicts.isEmpty()) {
      throw new ConflictingReadingException(conflicts);
    }
    readings.addAll(added);
    return added.size();
  }

  List<MetricReading> stored() {
    return List.copyOf(readings);
  }

  private static Optional<MetricReading> find(List<MetricReading> in, MetricReading reading) {
    return in.stream()
        .filter(stored ->
            stored.sensorId().equals(reading.sensorId())
                && stored.type() == reading.type()
                && stored.recordedAt().equals(reading.recordedAt()))
        .findFirst();
  }
}
