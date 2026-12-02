package com.niallmccarra.copperfjord;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

/**
 * The API key on writes, through the real security filter chain. The keys are in the tests'
 * config/application.properties. Each test's data is rolled back.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class ApiKeyIntegrationTest {

  private static final String KEY = "test-api-key-0123456789";
  private static final String ROTATED_KEY = "test-api-key-rotated-9876543210";

  @Autowired private WebApplicationContext context;

  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
  }

  @Test
  void aWriteWithoutAKeyIsRejected() throws Exception {
    mvc.perform(registerSensor())
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentType("application/problem+json"))
        .andExpect(jsonPath("$.status").value(401))
        .andExpect(jsonPath("$.title").value("Unauthorized"))
        .andExpect(jsonPath("$.instance").value("/api/v1/sensors"));
  }

  @Test
  void aWriteWithAWrongKeyIsRejected() throws Exception {
    mvc.perform(registerSensor().header("X-API-Key", "not-the-key-at-all-000"))
        .andExpect(status().isUnauthorized())
        .andExpect(content().contentType("application/problem+json"));
  }

  @ParameterizedTest
  @ValueSource(strings = {KEY, ROTATED_KEY})
  void aWriteWithAnyConfiguredKeyIsAccepted(String key) throws Exception {
    mvc.perform(registerSensor().header("X-API-Key", key)).andExpect(status().isCreated());
  }

  @Test
  void readingsNeedAKeyToo() throws Exception {
    mvc.perform(
            post("/api/v1/sensors/{id}/readings", 1)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"recordedAt\": \"2026-11-28T12:00:00Z\", \"metrics\": {}}"))
        .andExpect(status().isUnauthorized());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "/api/v1/sensors",
        "/api/v1/metrics/query?metrics=temperature&statistic=avg",
        "/actuator/health",
        "/actuator/health/readiness",
        "/v3/api-docs"
      })
  void readsHealthAndDocsNeedNoKey(String path) throws Exception {
    mvc.perform(get(path)).andExpect(status().isOk());
  }

  @Test
  void swaggerUiNeedsNoKey() throws Exception {
    mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
  }

  private static MockHttpServletRequestBuilder registerSensor() {
    return post("/api/v1/sensors")
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\": \"Eyre Square\", \"latitude\": 53.274, \"longitude\": -9.049}");
  }
}
