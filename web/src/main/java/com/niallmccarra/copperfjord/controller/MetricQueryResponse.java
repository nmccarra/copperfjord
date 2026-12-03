package com.niallmccarra.copperfjord.controller;

import com.niallmccarra.copperfjord.model.statistic.MetricQueryResult;
import com.niallmccarra.copperfjord.model.statistic.MetricStatistic;
import java.time.Instant;
import java.util.List;

/** The statistic computed per sensor and metric, with the range actually used. */
record MetricQueryResponse(String statistic, Instant from, Instant to, List<Result> results) {

  /** One sensor and metric: the computed value, its unit and how many readings it covers. */
  record Result(long sensorId, String metric, String unit, double value, long readings) {

    static Result from(MetricStatistic statistic) {
      return new Result(
          statistic.sensorId().value(),
          statistic.metric().apiName(),
          statistic.metric().unit(),
          statistic.value(),
          statistic.readings());
    }
  }

  static MetricQueryResponse from(MetricQueryResult result) {
    return new MetricQueryResponse(
        result.statistic().apiName(),
        result.range().from(),
        result.range().to(),
        result.results().stream().map(Result::from).toList());
  }
}
