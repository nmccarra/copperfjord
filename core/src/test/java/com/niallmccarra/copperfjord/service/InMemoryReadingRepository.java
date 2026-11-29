package com.niallmccarra.copperfjord.service;

import com.niallmccarra.copperfjord.model.MetricReading;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import java.util.ArrayList;
import java.util.List;

/** A {@link ReadingRepository} in memory, for use-case unit tests. */
class InMemoryReadingRepository implements ReadingRepository {

  private final List<MetricReading> readings = new ArrayList<>();

  @Override
  public void addAll(List<MetricReading> batch) {
    readings.addAll(batch);
  }

  List<MetricReading> stored() {
    return List.copyOf(readings);
  }
}
