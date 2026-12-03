package com.niallmccarra.copperfjord.repository;

import com.niallmccarra.copperfjord.model.MetricReading;
import java.util.List;

/** Stores metric readings. Implemented by an outbound adapter. */
public interface ReadingRepository {

  /**
   * Stores all the readings together: either every new reading is stored or none is. A reading
   * already stored for the same sensor, metric and time is skipped, so a retried write can't create
   * a duplicate.
   *
   * @return how many readings were stored; the rest were skipped
   */
  int addAll(List<MetricReading> readings);
}
