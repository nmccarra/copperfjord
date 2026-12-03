package com.niallmccarra.copperfjord.controller;

import com.niallmccarra.copperfjord.dto.statistic.MetricQueryResponse;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.model.statistic.Statistic;
import com.niallmccarra.copperfjord.service.MetricsQueryService;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Answers metrics queries, for example {@code GET
 * /api/v1/metrics/query?sensorIds=1&metrics=temperature,humidity&statistic=avg&from=…&to=…}.
 * Translates request parameters into a use-case call and nothing more.
 */
@RestController
@RequestMapping("/api/v1/metrics")
class MetricsController {

  private final MetricsQueryService metricsQueryService;

  MetricsController(MetricsQueryService metricsQueryService) {
    this.metricsQueryService = metricsQueryService;
  }

  /**
   * Lists are comma-separated or repeated. {@code sensorIds} omitted means every sensor; {@code
   * statistic} defaults to {@code avg}; {@code from} and {@code to} are optional but must come
   * together, with an offset, and default to the latest day.
   */
  @GetMapping("/query")
  MetricQueryResponse query(
      @RequestParam(required = false) List<Long> sensorIds,
      @RequestParam List<String> metrics,
      @RequestParam(defaultValue = "avg") String statistic,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime to) {
    var result =
        metricsQueryService.query(
            sensorIds == null
                ? Set.of()
                : sensorIds.stream().map(SensorId::new).collect(Collectors.toSet()),
            metrics.stream().map(MetricType::fromName).collect(Collectors.toSet()),
            Statistic.fromName(statistic),
            toInstant(from),
            toInstant(to));
    return MetricQueryResponse.from(result);
  }

  private static Instant toInstant(OffsetDateTime time) {
    return time == null ? null : time.toInstant();
  }
}
