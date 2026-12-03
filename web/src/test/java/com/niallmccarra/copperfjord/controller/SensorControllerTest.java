package com.niallmccarra.copperfjord.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.niallmccarra.copperfjord.error.ProblemDetailExceptionHandler;
import com.niallmccarra.copperfjord.exceptions.DuplicateSensorNameException;
import com.niallmccarra.copperfjord.exceptions.SensorNotFoundException;
import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.Sensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.service.SensorRegistrationService;
import com.niallmccarra.copperfjord.service.SensorRetrievalService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** The controller on its own: HTTP in and out, with the use cases mocked. */
class SensorControllerTest {

  private static final Instant CREATED_AT = Instant.parse("2026-11-28T12:00:00Z");
  private static final Sensor EYRE_SQUARE =
      new Sensor(new SensorId(1), "Eyre Square", new Coordinates(53.274, -9.049), CREATED_AT);

  private final SensorRegistrationService sensorRegistrationService =
      mock(SensorRegistrationService.class);
  private final SensorRetrievalService sensorRetrievalService = mock(SensorRetrievalService.class);
  private final MockMvc mvc =
      MockMvcBuilders.standaloneSetup(
              new SensorController(sensorRegistrationService, sensorRetrievalService))
          .setControllerAdvice(new ProblemDetailExceptionHandler())
          .build();

  @Test
  void registerReturns201WithLocationAndTheSensor() throws Exception {
    when(sensorRegistrationService.register(
            new NewSensor("Eyre Square", new Coordinates(53.274, -9.049))))
        .thenReturn(EYRE_SQUARE);

    mvc.perform(
            post("/api/v1/sensors")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {"name": "Eyre Square", "latitude": 53.274, "longitude": -9.049}
                    """))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "http://localhost/api/v1/sensors/1"))
        .andExpect(jsonPath("$.id").value(1))
        .andExpect(jsonPath("$.name").value("Eyre Square"))
        .andExpect(jsonPath("$.latitude").value(53.274))
        .andExpect(jsonPath("$.longitude").value(-9.049))
        .andExpect(jsonPath("$.createdAt").value("2026-11-28T12:00:00Z"));
  }

  @Test
  void registerRejectsMissingFieldsListingEachOne() throws Exception {
    mvc.perform(
            post("/api/v1/sensors")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \" \"}"))
        .andExpect(status().isBadRequest())
        .andExpect(
            jsonPath("$.errors[*].field")
                .value(containsInAnyOrder("name", "latitude", "longitude")));

    verifyNoInteractions(sensorRegistrationService);
  }

  @Test
  void registerRejectsCoordinatesOutOfRangeWithTheDomainMessage() throws Exception {
    mvc.perform(
            post("/api/v1/sensors")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \"Nowhere\", \"latitude\": 91, \"longitude\": 0}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.detail").value("Latitude must be between -90 and 90, was 91.0"));

    verifyNoInteractions(sensorRegistrationService);
  }

  @Test
  void registerReturns409ForADuplicateName() throws Exception {
    when(sensorRegistrationService.register(any()))
        .thenThrow(new DuplicateSensorNameException("Eyre Square"));

    mvc.perform(
            post("/api/v1/sensors")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\": \"Eyre Square\", \"latitude\": 53.274, \"longitude\": -9.049}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.title").value("Sensor already exists"))
        .andExpect(jsonPath("$.name").value("Eyre Square"));
  }

  @Test
  void listReturnsEverySensor() throws Exception {
    var salthill =
        new Sensor(
            new SensorId(2), "Salthill Promenade", new Coordinates(53.259, -9.078), CREATED_AT);
    when(sensorRetrievalService.all()).thenReturn(List.of(EYRE_SQUARE, salthill));

    mvc.perform(get("/api/v1/sensors"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].name").value("Eyre Square"))
        .andExpect(jsonPath("$[1].name").value("Salthill Promenade"));
  }

  @Test
  void getReturnsTheSensor() throws Exception {
    when(sensorRetrievalService.byId(new SensorId(1))).thenReturn(EYRE_SQUARE);

    mvc.perform(get("/api/v1/sensors/1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Eyre Square"));
  }

  @Test
  void getReturns404ForAnUnknownSensor() throws Exception {
    when(sensorRetrievalService.byId(new SensorId(42)))
        .thenThrow(new SensorNotFoundException(new SensorId(42)));

    mvc.perform(get("/api/v1/sensors/42"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.sensorId").value(42));
  }

  @Test
  void getReturns400ForAnInvalidId() throws Exception {
    mvc.perform(get("/api/v1/sensors/0")).andExpect(status().isBadRequest());
    mvc.perform(get("/api/v1/sensors/abc")).andExpect(status().isBadRequest());

    verifyNoInteractions(sensorRetrievalService);
  }
}
