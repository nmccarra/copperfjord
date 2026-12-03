package com.niallmccarra.copperfjord.repository;

import com.niallmccarra.copperfjord.exceptions.ConflictingReadingException;
import com.niallmccarra.copperfjord.model.reading.MetricReading;
import java.util.List;

/** Stores metric readings. Implemented by an outbound adapter. */
public interface ReadingRepository {

  /**
   * Stores all the readings together: either every new reading is stored or none is. A reading
   * already stored for the same sensor, metric and time with the same value is skipped, so a
   * retried write can't create a duplicate.
   *
   * @return how many readings were stored; the rest were skipped
   * @throws ConflictingReadingException if a reading is already stored with a different value; then
   *     nothing is stored
   */
  int addAll(List<MetricReading> readings);
}
