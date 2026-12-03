package com.niallmccarra.copperfjord;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.reading.MetricReading;
import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import com.niallmccarra.copperfjord.repository.SensorRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * End to end: real readings in Postgres, queried over HTTP through the controller, use case and
 * SQL. Each test's data is rolled back.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class MetricsApiIntegrationTest {

  private static final Instant WEEK_START = Instant.parse("2026-11-16T00:00:00Z");

  @Autowired private WebApplicationContext context;
  @Autowired private SensorRepository sensors;
  @Autowired private ReadingRepository readings;

  private MockMvc mvc;
  private SensorId eyreSquare;

  @BeforeEach
  void setUp() {
    mvc = MockMvcBuilders.webAppContextSetup(context).build();
    eyreSquare = sensors.add(new NewSensor("Eyre Square", new Coordinates(53.274, -9.049))).id();
    readings.addAll(
        List.of(
            new MetricReading(
                eyreSquare, MetricType.TEMPERATURE, 8, WEEK_START.plus(Duration.ofDays(1))),
            new MetricReading(
                eyreSquare, MetricType.TEMPERATURE, 12, WEEK_START.plus(Duration.ofDays(3))),
            new MetricReading(
                eyreSquare, MetricType.HUMIDITY, 90, WEEK_START.plus(Duration.ofDays(2)))));
  }

  @Test
  void averagesTemperatureAndHumidityForASensorOverAWeek() throws Exception {
    mvc.perform(
            get("/api/v1/metrics/query")
                .param("sensorIds", String.valueOf(eyreSquare.value()))
                .param("metrics", "temperature,humidity")
                .param("statistic", "avg")
                .param("from", "2026-11-16T00:00:00Z")
                .param("to", "2026-11-23T00:00:00Z"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.results.length()").value(2))
        .andExpect(jsonPath("$.results[0].metric").value("humidity"))
        .andExpect(jsonPath("$.results[0].value").value(90.0))
        .andExpect(jsonPath("$.results[1].metric").value("temperature"))
        .andExpect(jsonPath("$.results[1].value").value(10.0))
        .andExpect(jsonPath("$.results[1].readings").value(2));
  }

  @Test
  void defaultsToTheLatestDay() throws Exception {
    var anHourAgo = Instant.now().minus(1, ChronoUnit.HOURS);
    readings.addAll(List.of(new MetricReading(eyreSquare, MetricType.WIND_SPEED, 22, anHourAgo)));

    mvc.perform(
            get("/api/v1/metrics/query")
                .param("sensorIds", String.valueOf(eyreSquare.value()))
                .param("metrics", "wind_speed"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statistic").value("avg"))
        .andExpect(jsonPath("$.results[0].value").value(22.0));
  }

  @Test
  void rejectsARangeLongerThan31Days() throws Exception {
    mvc.perform(
            get("/api/v1/metrics/query")
                .param("metrics", "temperature")
                .param("from", "2026-10-01T00:00:00Z")
                .param("to", "2026-11-28T00:00:00Z"))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.detail")
                .value("The date range must be between 1 and 31 days, was 58 days"));
  }

  @Test
  void returns404ForAnUnknownSensor() throws Exception {
    mvc.perform(
            get("/api/v1/metrics/query")
                .param("metrics", "temperature")
                .param("sensorIds", "999999"))
        .andExpect(status().isNotFound());
  }
}
