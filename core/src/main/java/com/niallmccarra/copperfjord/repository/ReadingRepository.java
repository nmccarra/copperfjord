package com.niallmccarra.copperfjord.repository;

import com.niallmccarra.copperfjord.model.MetricReading;
import java.util.List;

/** Stores metric readings. Implemented by an outbound adapter. */
public interface ReadingRepository {

  /** Stores all the readings together: either every reading is stored or none is. */
  void addAll(List<MetricReading> readings);
}
