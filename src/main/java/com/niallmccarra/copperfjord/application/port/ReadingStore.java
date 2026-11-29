package com.niallmccarra.copperfjord.application.port;

import com.niallmccarra.copperfjord.domain.MetricReading;
import java.util.List;

/** Stores metric readings. Implemented by an outbound adapter. */
public interface ReadingStore {

  /** Stores all the readings together: either every reading is stored or none is. */
  void addAll(List<MetricReading> readings);
}
