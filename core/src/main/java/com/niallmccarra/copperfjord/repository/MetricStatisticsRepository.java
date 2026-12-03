package com.niallmccarra.copperfjord.repository;

import com.niallmccarra.copperfjord.model.statistic.MetricQuery;
import com.niallmccarra.copperfjord.model.statistic.MetricStatistic;
import java.util.List;

/** Computes statistics over stored readings. Implemented by the persistence module. */
public interface MetricStatisticsRepository {

  /**
   * One result per sensor and metric that has at least one reading in the query's range (from
   * inclusive, to exclusive), ordered by sensor ID then metric. Combinations with no readings are
   * left out rather than returned as zero.
   */
  List<MetricStatistic> compute(MetricQuery query);
}
