package com.niallmccarra.copperfjord.adapter.in.web;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * End to end through the real application: controller, use case, persistence adapter and Postgres.
 * Each test's data is rolled back.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class SensorApiIntegrationTest {

  private static final String EYRE_SQUARE =
      "{\"name\": \"Eyre Square\", \"latitude\": 53.274, \"longitude\": -9.049}";

  @Autowired private WebApplicationContext context;

  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    mvc = MockMvcBuilders.webAppContextSetup(context).build();
  }

  @Test
  void registeredSensorCanBeFetchedAndListed() throws Exception {
    var location =
        mvc.perform(
                post("/api/v1/sensors")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(EYRE_SQUARE))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.createdAt").value(matchesPattern("\\d{4}-\\d{2}-\\d{2}T.*Z")))
            .andReturn()
            .getResponse()
            .getHeader("Location");

    mvc.perform(get(location))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Eyre Square"))
        .andExpect(jsonPath("$.latitude").value(53.274));

    mvc.perform(get("/api/v1/sensors"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[?(@.name == 'Eyre Square')]").exists());
  }

  @Test
  void duplicateNameIs409FromTheDatabaseConstraint() throws Exception {
    mvc.perform(
            post("/api/v1/sensors").contentType(MediaType.APPLICATION_JSON).content(EYRE_SQUARE))
        .andExpect(status().isCreated());

    mvc.perform(
            post("/api/v1/sensors").contentType(MediaType.APPLICATION_JSON).content(EYRE_SQUARE))
        .andExpect(status().isConflict())
        .andExpect(header().string("Content-Type", "application/problem+json"))
        .andExpect(jsonPath("$.detail").value("A sensor named 'Eyre Square' already exists"));
  }

  @Test
  void unknownSensorIs404() throws Exception {
    mvc.perform(get("/api/v1/sensors/999999"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.instance").value("/api/v1/sensors/999999"));
  }
}
