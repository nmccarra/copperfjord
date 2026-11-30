package com.niallmccarra.copperfjord.controller;

import com.niallmccarra.copperfjord.model.InvalidReadingException;
import com.niallmccarra.copperfjord.model.MetricType;
import com.niallmccarra.copperfjord.model.SensorId;
import com.niallmccarra.copperfjord.service.IngestReadings;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Accepts the metric values a sensor reports. Translates HTTP to the use case and nothing more. */
@Tag(name = "Readings", description = "Submit sensor readings")
@RestController
@RequestMapping("/api/v1/sensors/{sensorId}/readings")
class ReadingController {

  private final IngestReadings ingestReadings;

  ReadingController(IngestReadings ingestReadings) {
    this.ingestReadings = ingestReadings;
  }

  @Operation(
      summary = "Submit the readings a sensor took at one moment",
      description = "All readings are stored or none are.")
  @ApiResponse(responseCode = "201", description = "Stored")
  @ApiResponse(
      responseCode = "400",
      description =
          "No offset on recordedAt, a time in the future, an unknown metric or a value out of range",
      content =
          @Content(
              mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
              schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(
      responseCode = "404",
      description = "No sensor with this ID",
      content =
          @Content(
              mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
              schema = @Schema(implementation = ProblemDetail.class)))
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  IngestReadingsResponse ingest(
      @PathVariable long sensorId, @Valid @RequestBody IngestReadingsRequest request) {
    var id = new SensorId(sensorId);
    var recordedAt = request.recordedAt().toInstant();
    var stored = ingestReadings.ingest(id, recordedAt, toMetricTypes(request.metrics()));
    return new IngestReadingsResponse(id.value(), recordedAt, stored.size());
  }

  /** Converts client metric names to domain types; the domain rejects unknown names. */
  private static Map<MetricType, Double> toMetricTypes(Map<String, Double> metrics) {
    var byType = new EnumMap<MetricType, Double>(MetricType.class);
    metrics.forEach((name, value) -> {
      var type = MetricType.fromName(name);
      if (byType.putIfAbsent(type, value) != null) {
        throw new InvalidReadingException("Metric '%s' is given more than once".formatted(name));
      }
    });
    return byType;
  }
}
