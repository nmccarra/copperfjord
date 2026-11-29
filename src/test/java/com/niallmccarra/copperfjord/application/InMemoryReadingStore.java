package com.niallmccarra.copperfjord.application;

import com.niallmccarra.copperfjord.application.port.ReadingStore;
import com.niallmccarra.copperfjord.domain.MetricReading;
import java.util.ArrayList;
import java.util.List;

/** A {@link ReadingStore} in memory, for use-case unit tests. */
class InMemoryReadingStore implements ReadingStore {

  private final List<MetricReading> readings = new ArrayList<>();

  @Override
  public void addAll(List<MetricReading> batch) {
    readings.addAll(batch);
  }

  List<MetricReading> stored() {
    return List.copyOf(readings);
  }
}
