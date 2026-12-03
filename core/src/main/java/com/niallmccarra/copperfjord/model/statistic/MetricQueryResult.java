package com.niallmccarra.copperfjord.model.statistic;

import java.util.List;

/** The answer to a metrics query, with the range actually used (the default when none is given). */
public record MetricQueryResult(
    Statistic statistic, DateRange range, List<MetricStatistic> results) {

  public MetricQueryResult {
    results = List.copyOf(results);
  }
}
