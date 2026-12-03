package com.niallmccarra.copperfjord.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.niallmccarra.copperfjord.error.ProblemDetailExceptionHandler;
import com.niallmccarra.copperfjord.exceptions.InvalidDateRangeException;
import com.niallmccarra.copperfjord.exceptions.SensorNotFoundException;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.model.statistic.DateRange;
import com.niallmccarra.copperfjord.model.statistic.MetricQueryResult;
import com.niallmccarra.copperfjord.model.statistic.MetricStatistic;
import com.niallmccarra.copperfjord.model.statistic.Statistic;
import com.niallmccarra.copperfjord.service.MetricsQueryService;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** The controller on its own: request parameters in, JSON out, with the use case mocked. */
class MetricsControllerTest {

  private static final Instant FROM = Instant.parse("2026-11-21T00:00:00Z");
  private static final Instant TO = Instant.parse("2026-11-28T00:00:00Z");

  private final MetricsQueryService metricsQueryService = mock(MetricsQueryService.class);
  private final MockMvc mvc =
      MockMvcBuilders.standaloneSetup(new MetricsController(metricsQueryService))
          .setControllerAdvice(new ProblemDetailExceptionHandler())
          .build();

  @Test
  void returnsTheStatisticPerSensorAndMetricWithUnits() throws Exception {
    when(metricsQueryService.query(
            Set.of(new SensorId(1)),
            Set.of(MetricType.TEMPERATURE, MetricType.HUMIDITY),
            Statistic.AVG,
            FROM,
            TO))
        .thenReturn(
            new MetricQueryResult(
                Statistic.AVG,
                new DateRange(FROM, TO),
                List.of(
                    new MetricStatistic(new SensorId(1), MetricType.HUMIDITY, 82.5, 672),
                    new MetricStatistic(new SensorId(1), MetricType.TEMPERATURE, 9.4, 672))));

    mvc.perform(
            get("/api/v1/metrics/query")
                .param("sensorIds", "1")
                .param("metrics", "temperature,humidity")
                .param("statistic", "avg")
                .param("from", "2026-11-21T00:00:00Z")
                .param("to", "2026-11-28T00:00:00Z"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statistic").value("avg"))
        .andExpect(jsonPath("$.from").value("2026-11-21T00:00:00Z"))
        .andExpect(jsonPath("$.to").value("2026-11-28T00:00:00Z"))
        .andExpect(jsonPath("$.results.length()").value(2))
        .andExpect(jsonPath("$.results[1].sensorId").value(1))
        .andExpect(jsonPath("$.results[1].metric").value("temperature"))
        .andExpect(jsonPath("$.results[1].unit").value("°C"))
        .andExpect(jsonPath("$.results[1].value").value(9.4))
        .andExpect(jsonPath("$.results[1].readings").value(672));
  }

  @Test
  void defaultsToAllSensorsTheAverageAndTheLatestDay() throws Exception {
    when(metricsQueryService.query(any(), any(), any(), any(), any()))
        .thenReturn(
            new MetricQueryResult(
                Statistic.AVG, new DateRange(TO.minus(Duration.ofDays(1)), TO), List.of()));

    mvc.perform(get("/api/v1/metrics/query").param("metrics", "wind_speed"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.results.length()").value(0));

    verify(metricsQueryService)
        .query(
            eq(Set.of()), eq(Set.of(MetricType.WIND_SPEED)), eq(Statistic.AVG), isNull(), isNull());
  }

  @Test
  void acceptsRepeatedParametersAsWellAsCommaSeparated() throws Exception {
    when(metricsQueryService.query(any(), any(), any(), any(), any()))
        .thenReturn(new MetricQueryResult(Statistic.MAX, new DateRange(FROM, TO), List.of()));

    mvc.perform(
            get("/api/v1/metrics/query")
                .param("sensorIds", "1", "2")
                .param("metrics", "temperature")
                .param("statistic", "MAX"))
        .andExpect(status().isOk());

    verify(metricsQueryService)
        .query(
            eq(Set.of(new SensorId(1), new SensorId(2))),
            eq(Set.of(MetricType.TEMPERATURE)),
            eq(Statistic.MAX),
            isNull(),
            isNull());
  }

  @Test
  void requiresMetrics() throws Exception {
    mvc.perform(get("/api/v1/metrics/query")).andExpect(status().isBadRequest());
    verifyNoInteractions(metricsQueryService);
  }

  @Test
  void rejectsAnUnknownMetric() throws Exception {
    mvc.perform(get("/api/v1/metrics/query").param("metrics", "pressure"))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.detail")
                .value(
                    "Unknown metric 'pressure'; expected one of temperature, humidity, wind_speed"));
    verifyNoInteractions(metricsQueryService);
  }

  @Test
  void rejectsAnUnknownStatistic() throws Exception {
    mvc.perform(
            get("/api/v1/metrics/query")
                .param("metrics", "temperature")
                .param("statistic", "median"))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.detail")
                .value("Unknown statistic 'median'; expected one of min, max, avg"));
    verifyNoInteractions(metricsQueryService);
  }

  @Test
  void rejectsSum() throws Exception {
    mvc.perform(
            get("/api/v1/metrics/query").param("metrics", "temperature").param("statistic", "sum"))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.detail").value("Unknown statistic 'sum'; expected one of min, max, avg"));
    verifyNoInteractions(metricsQueryService);
  }

  @Test
  void rejectsInvalidSensorIds() throws Exception {
    mvc.perform(
            get("/api/v1/metrics/query").param("metrics", "temperature").param("sensorIds", "0"))
        .andExpect(status().isBadRequest());
    mvc.perform(
            get("/api/v1/metrics/query").param("metrics", "temperature").param("sensorIds", "abc"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(metricsQueryService);
  }

  @Test
  void rejectsATimeWithoutAnOffset() throws Exception {
    mvc.perform(
            get("/api/v1/metrics/query")
                .param("metrics", "temperature")
                .param("from", "2026-11-21T00:00:00")
                .param("to", "2026-11-28T00:00:00"))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(metricsQueryService);
  }

  @Test
  void returns400ForAnInvalidRange() throws Exception {
    when(metricsQueryService.query(any(), any(), any(), any(), any()))
        .thenThrow(new InvalidDateRangeException("'from' and 'to' must be given together"));

    mvc.perform(
            get("/api/v1/metrics/query")
                .param("metrics", "temperature")
                .param("from", "2026-11-21T00:00:00Z"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("'from' and 'to' must be given together"));
  }

  @Test
  void returns404ForAnUnknownSensor() throws Exception {
    when(metricsQueryService.query(any(), any(), any(), any(), any()))
        .thenThrow(new SensorNotFoundException(new SensorId(42)));

    mvc.perform(
            get("/api/v1/metrics/query").param("metrics", "temperature").param("sensorIds", "42"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.sensorId").value(42));
  }
}
