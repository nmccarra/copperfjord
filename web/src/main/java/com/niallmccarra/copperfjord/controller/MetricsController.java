package com.niallmccarra.copperfjord.controller;

import com.niallmccarra.copperfjord.model.MetricType;
import com.niallmccarra.copperfjord.model.SensorId;
import com.niallmccarra.copperfjord.model.Statistic;
import com.niallmccarra.copperfjord.service.QueryMetrics;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Answers metrics queries, for example {@code GET
 * /api/v1/metrics/query?sensorIds=1&metrics=temperature,humidity&statistic=avg&from=…&to=…}.
 * Translates request parameters into a use-case call and nothing more.
 */
@Tag(name = "Metrics", description = "Query statistics over readings")
@RestController
@RequestMapping("/api/v1/metrics")
class MetricsController {

  private final QueryMetrics queryMetrics;

  MetricsController(QueryMetrics queryMetrics) {
    this.queryMetrics = queryMetrics;
  }

  /**
   * Lists are comma-separated or repeated. {@code sensorIds} omitted means every sensor; {@code
   * statistic} defaults to {@code avg}; {@code from} and {@code to} are optional but must come
   * together, with an offset, and default to the latest day.
   */
  @Operation(
      summary = "Query a statistic per sensor and metric",
      description =
          "One result per sensor and metric with readings in the range. `from` is inclusive and"
              + " `to` exclusive.")
  @ApiResponse(responseCode = "200", description = "The results")
  @ApiResponse(
      responseCode = "400",
      description = "An unknown metric or statistic, or an invalid range",
      content =
          @Content(
              mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
              schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(
      responseCode = "404",
      description = "An unknown sensor ID",
      content =
          @Content(
              mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
              schema = @Schema(implementation = ProblemDetail.class)))
  @GetMapping("/query")
  MetricQueryResponse query(
      @Parameter(description = "Sensor IDs, comma-separated. All sensors if left out.")
          @RequestParam(required = false)
          List<Long> sensorIds,
      @Parameter(
              description = "Metrics, comma-separated",
              array =
                  @ArraySchema(
                      schema =
                          @Schema(allowableValues = {"temperature", "humidity", "wind_speed"})))
          @RequestParam
          List<String> metrics,
      @Parameter(
              schema =
                  @Schema(
                      allowableValues = {"min", "max", "sum", "avg"},
                      defaultValue = "avg"))
          @RequestParam(defaultValue = "avg")
          String statistic,
      @Parameter(
              description =
                  "Start of the range, inclusive, with an offset. Give with `to`, or leave both out"
                      + " for the last 24 hours. The range must be 1 to 31 days.")
          @RequestParam(required = false)
          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime from,
      @Parameter(description = "End of the range, exclusive, with an offset")
          @RequestParam(required = false)
          @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          OffsetDateTime to) {
    var result =
        queryMetrics.query(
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
