package com.niallmccarra.copperfjord.adapter.in.web;

import com.niallmccarra.copperfjord.application.IngestReadings;
import com.niallmccarra.copperfjord.domain.InvalidReadingException;
import com.niallmccarra.copperfjord.domain.MetricType;
import com.niallmccarra.copperfjord.domain.SensorId;
import jakarta.validation.Valid;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Accepts the metric values a sensor reports. Translates HTTP to the use case and nothing more. */
@RestController
@RequestMapping("/api/v1/sensors/{sensorId}/readings")
class ReadingController {

  private final IngestReadings ingestReadings;

  ReadingController(IngestReadings ingestReadings) {
    this.ingestReadings = ingestReadings;
  }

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
