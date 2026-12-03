package com.niallmccarra.copperfjord.controller;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.niallmccarra.copperfjord.exceptions.InvalidReadingException;
import com.niallmccarra.copperfjord.exceptions.InvalidSensorException;
import com.niallmccarra.copperfjord.exceptions.SensorNotFoundException;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Checks each error response through MockMvc, using a test-only controller that throws on demand.
 * Real controllers arrive with #4 onwards.
 */
class ProblemDetailExceptionHandlerTest {

  private static final MediaType PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON;

  private final MockMvc mvc =
      MockMvcBuilders.standaloneSetup(new FailingController())
          .setControllerAdvice(new ProblemDetailExceptionHandler())
          .build();

  @Test
  void invalidReadingIs400WithTheDomainMessage() throws Exception {
    mvc.perform(get("/test/invalid-reading"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.title").value("Invalid request"))
        .andExpect(
            jsonPath("$.detail").value("HUMIDITY must be between 0.0 and 100.0 %, was 140.0"))
        .andExpect(jsonPath("$.instance").value("/test/invalid-reading"));
  }

  @Test
  void invalidSensorIs400() throws Exception {
    mvc.perform(get("/test/invalid-sensor"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
        .andExpect(jsonPath("$.detail").value("Latitude must be between -90 and 90, was 91.0"));
  }

  @Test
  void unknownSensorIs404WithTheSensorId() throws Exception {
    mvc.perform(get("/test/sensors/42"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Sensor not found"))
        .andExpect(jsonPath("$.detail").value("No sensor with ID 42"))
        .andExpect(jsonPath("$.sensorId").value(42));
  }

  @Test
  void unexpectedErrorIs500WithoutLeakingDetails() throws Exception {
    mvc.perform(get("/test/unexpected"))
        .andExpect(status().isInternalServerError())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Internal server error"))
        .andExpect(jsonPath("$.detail").value("An unexpected error occurred."))
        .andExpect(content().string(not(containsString("hunter2"))));
  }

  @Test
  void beanValidationFailureIs400ListingEachInvalidField() throws Exception {
    mvc.perform(
            post("/test/body")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\": \" \", \"latitude\": null}"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
        .andExpect(jsonPath("$.title").value("Invalid request"))
        .andExpect(jsonPath("$.errors[*].field").value(containsInAnyOrder("name", "latitude")))
        .andExpect(jsonPath("$.instance").value("/test/body"));
  }

  @Test
  void malformedJsonIs400() throws Exception {
    mvc.perform(post("/test/body").contentType(MediaType.APPLICATION_JSON).content("{not json"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.instance").value("/test/body"));
  }

  @RestController
  static class FailingController {

    @GetMapping("/test/invalid-reading")
    void invalidReading() {
      throw new InvalidReadingException("HUMIDITY must be between 0.0 and 100.0 %, was 140.0");
    }

    @GetMapping("/test/invalid-sensor")
    void invalidSensor() {
      throw new InvalidSensorException("Latitude must be between -90 and 90, was 91.0");
    }

    @GetMapping("/test/sensors/{id}")
    void unknownSensor(@PathVariable long id) {
      throw new SensorNotFoundException(new SensorId(id));
    }

    @GetMapping("/test/unexpected")
    void unexpected() {
      throw new IllegalStateException("connection refused: password=hunter2");
    }

    @PostMapping("/test/body")
    void body(@Valid @RequestBody Body body) {}

    record Body(@NotBlank String name, @NotNull Double latitude) {}
  }
}
