package com.niallmccarra.copperfjord.controller;

import com.niallmccarra.copperfjord.dto.reading.IngestReadingsRequest;
import com.niallmccarra.copperfjord.dto.reading.IngestReadingsResponse;
import com.niallmccarra.copperfjord.exceptions.InvalidReadingException;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.service.ReadingIngestionService;
import jakarta.validation.Valid;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Accepts the metric values a sensor reports. Translates HTTP to the use case and nothing more. */
@RestController
@RequestMapping("/api/v1/sensors/{sensorId}/readings")
class ReadingController {

  private final ReadingIngestionService readingIngestionService;

  ReadingController(ReadingIngestionService readingIngestionService) {
    this.readingIngestionService = readingIngestionService;
  }

  /**
   * 201 Created if any reading was stored. 200 OK if every reading was already stored, for example
   * when a sensor retries: nothing new was created, but the request succeeded.
   */
  @PostMapping
  ResponseEntity<IngestReadingsResponse> ingest(
      @PathVariable long sensorId, @Valid @RequestBody IngestReadingsRequest request) {
    var id = new SensorId(sensorId);
    var recordedAt = request.recordedAt().toInstant();
    var result = readingIngestionService.ingest(id, recordedAt, toMetricTypes(request.metrics()));
    return ResponseEntity.status(result.anyInserted() ? HttpStatus.CREATED : HttpStatus.OK)
        .body(
            new IngestReadingsResponse(
                id.value(), recordedAt, result.inserted(), result.duplicates()));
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
