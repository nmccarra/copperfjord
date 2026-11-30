package com.niallmccarra.copperfjord;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** The OpenAPI spec generated from the real application, and the Swagger UI that renders it. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class OpenApiIntegrationTest {

  @Autowired private WebApplicationContext context;

  private MockMvc mvc;

  @BeforeEach
  void setUp() {
    mvc = MockMvcBuilders.webAppContextSetup(context).build();
  }

  @Test
  void specDocumentsEveryEndpoint() throws Exception {
    mvc.perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.openapi").value(startsWith("3.")))
        .andExpect(jsonPath("$.info.title").value("copperfjord API"))
        .andExpect(jsonPath("$.info.version").value("v1"))
        .andExpect(jsonPath("$.servers[0].url").value("/"))
        .andExpect(jsonPath("$.paths['/api/v1/sensors'].get").exists())
        .andExpect(jsonPath("$.paths['/api/v1/sensors'].post").exists())
        .andExpect(jsonPath("$.paths['/api/v1/sensors/{id}'].get").exists())
        .andExpect(jsonPath("$.paths['/api/v1/sensors/{sensorId}/readings'].post").exists())
        .andExpect(jsonPath("$.paths['/api/v1/metrics/query'].get").exists());
  }

  @Test
  void specDescribesTheQueryParameters() throws Exception {
    mvc.perform(get("/v3/api-docs"))
        .andExpect(
            jsonPath("$.paths['/api/v1/metrics/query'].get.parameters[*].name")
                .value(containsInAnyOrder("sensorIds", "metrics", "statistic", "from", "to")));
  }

  @Test
  void specContainsOnlyTheApi() throws Exception {
    mvc.perform(get("/v3/api-docs"))
        .andExpect(jsonPath("$.paths['/actuator/health']").doesNotExist());
  }

  @Test
  void swaggerUiIsServed() throws Exception {
    mvc.perform(get("/swagger-ui.html"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/swagger-ui/index.html"));
  }
}
