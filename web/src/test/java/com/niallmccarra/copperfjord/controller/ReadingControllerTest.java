package com.niallmccarra.copperfjord.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.niallmccarra.copperfjord.error.ProblemDetailExceptionHandler;
import com.niallmccarra.copperfjord.exceptions.ConflictingReadingException;
import com.niallmccarra.copperfjord.exceptions.SensorNotFoundException;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.reading.IngestResult;
import com.niallmccarra.copperfjord.model.reading.ReadingConflict;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.service.ReadingIngestionService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** The controller on its own: HTTP in and out, with the use case mocked. */
class ReadingControllerTest {

  private static final SensorId SENSOR = new SensorId(1);
  private static final Instant NOON = Instant.parse("2026-11-28T12:00:00Z");

  private final ReadingIngestionService readingIngestionService =
      mock(ReadingIngestionService.class);
  private final MockMvc mvc =
      MockMvcBuilders.standaloneSetup(new ReadingController(readingIngestionService))
          .setControllerAdvice(new ProblemDetailExceptionHandler())
          .build();

  @Test
  void ingestsAndReturns201WithASummary() throws Exception {
    when(readingIngestionService.ingest(
            SENSOR, NOON, Map.of(MetricType.TEMPERATURE, 9.4, MetricType.WIND_SPEED, 22.0)))
        .thenReturn(new IngestResult(1, 1));

    submit(
            "/api/v1/sensors/1/readings",
            """
            {"recordedAt": "2026-11-28T12:00:00Z", "metrics": {"temperature": 9.4, "wind_speed": 22}}
            """)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.sensorId").value(1))
        .andExpect(jsonPath("$.recordedAt").value("2026-11-28T12:00:00Z"))
        .andExpect(jsonPath("$.inserted").value(1))
        .andExpect(jsonPath("$.duplicates").value(1));
  }

  @Test
  void returns200WhenEveryReadingWasAlreadyStored() throws Exception {
    when(readingIngestionService.ingest(eq(SENSOR), eq(NOON), any()))
        .thenReturn(new IngestResult(0, 1));

    submit(
            "/api/v1/sensors/1/readings",
            """
            {"recordedAt": "2026-11-28T12:00:00Z", "metrics": {"temperature": 9.4}}
            """)
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.inserted").value(0))
        .andExpect(jsonPath("$.duplicates").value(1));
  }

  @Test
  void convertsAnOffsetTimestampToTheSameInstant() throws Exception {
    when(readingIngestionService.ingest(eq(SENSOR), eq(NOON), any()))
        .thenReturn(new IngestResult(1, 0));

    submit(
            "/api/v1/sensors/1/readings",
            """
            {"recordedAt": "2026-11-28T13:00:00+01:00", "metrics": {"temperature": 9.4}}
            """)
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.recordedAt").value("2026-11-28T12:00:00Z"));
  }

  @Test
  void rejectsMissingTimeAndMetrics() throws Exception {
    submit("/api/v1/sensors/1/readings", "{}")
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[*].field").value(hasItem("recordedAt")))
        .andExpect(jsonPath("$.errors[*].field").value(hasItem("metrics")));
    verifyNoInteractions(readingIngestionService);
  }

  @Test
  void rejectsANullMetricValue() throws Exception {
    submit(
            "/api/v1/sensors/1/readings",
            """
            {"recordedAt": "2026-11-28T12:00:00Z", "metrics": {"temperature": null}}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errors[0].field").value("metrics[temperature]"));
    verifyNoInteractions(readingIngestionService);
  }

  @Test
  void rejectsATimestampWithoutAnOffset() throws Exception {
    submit(
            "/api/v1/sensors/1/readings",
            """
            {"recordedAt": "2026-11-28T12:00:00", "metrics": {"temperature": 9.4}}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.title").value("Unreadable request body"))
        .andExpect(jsonPath("$.detail").value(containsString("timestamps include an offset")));
    verifyNoInteractions(readingIngestionService);
  }

  @Test
  void rejectsAnUnknownMetricListingTheValidOnes() throws Exception {
    submit(
            "/api/v1/sensors/1/readings",
            """
            {"recordedAt": "2026-11-28T12:00:00Z", "metrics": {"pressure": 1013}}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.detail")
                .value(
                    "Unknown metric 'pressure'; expected one of temperature, humidity, wind_speed"));
    verifyNoInteractions(readingIngestionService);
  }

  @Test
  void rejectsTheSameMetricGivenTwiceInDifferentCase() throws Exception {
    submit(
            "/api/v1/sensors/1/readings",
            """
            {"recordedAt": "2026-11-28T12:00:00Z", "metrics": {"temperature": 9.4, "TEMPERATURE": 9.5}}
            """)
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("Metric 'TEMPERATURE' is given more than once"));
    verifyNoInteractions(readingIngestionService);
  }

  @Test
  void returns404ForAnUnknownSensor() throws Exception {
    when(readingIngestionService.ingest(eq(new SensorId(42)), any(), any()))
        .thenThrow(new SensorNotFoundException(new SensorId(42)));

    submit(
            "/api/v1/sensors/42/readings",
            """
            {"recordedAt": "2026-11-28T12:00:00Z", "metrics": {"temperature": 9.4}}
            """)
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.sensorId").value(42));
  }

  @Test
  void returns409ListingEachConflict() throws Exception {
    when(readingIngestionService.ingest(eq(SENSOR), eq(NOON), any()))
        .thenThrow(
            new ConflictingReadingException(
                List.of(new ReadingConflict(SENSOR, MetricType.TEMPERATURE, NOON, 9.4, 10.1))));

    submit(
            "/api/v1/sensors/1/readings",
            """
            {"recordedAt": "2026-11-28T12:00:00Z", "metrics": {"temperature": 10.1}}
            """)
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.title").value("Reading already stored with a different value"))
        .andExpect(jsonPath("$.instance").value("/api/v1/sensors/1/readings"))
        .andExpect(jsonPath("$.conflicts[0].sensorId").value(1))
        .andExpect(jsonPath("$.conflicts[0].metric").value("temperature"))
        .andExpect(jsonPath("$.conflicts[0].recordedAt").value("2026-11-28T12:00:00Z"))
        .andExpect(jsonPath("$.conflicts[0].storedValue").value(9.4))
        .andExpect(jsonPath("$.conflicts[0].sentValue").value(10.1));
  }

  private ResultActions submit(String path, String body) throws Exception {
    return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
  }
}
