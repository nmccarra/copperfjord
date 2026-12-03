package com.niallmccarra.copperfjord;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.statistic.Statistic;
import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * The OpenAPI spec generated from the real application, and the Swagger UI that renders it. Also
 * writes the spec to {@code build/openapi/openapi.json}, which the release workflow attaches to
 * each GitHub release.
 */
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
  void specDocumentsStatusCodesAndProblemResponses() throws Exception {
    mvc.perform(get("/v3/api-docs"))
        .andExpect(jsonPath("$.paths['/api/v1/sensors'].post.responses['201']").exists())
        .andExpect(jsonPath("$.paths['/api/v1/sensors'].post.responses['200']").doesNotExist())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/sensors'].post.responses['409'].content['application/problem+json']")
                .exists())
        .andExpect(jsonPath("$.paths['/api/v1/sensors/{id}'].get.responses['404']").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/sensors/{sensorId}/readings'].post.responses['404']")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/sensors/{sensorId}/readings'].post.responses['201'].content['application/json']")
                .exists())
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/sensors/{sensorId}/readings'].post.responses['200'].content['application/json']")
                .exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/sensors/{sensorId}/readings'].post.responses['409']")
                .exists())
        .andExpect(jsonPath("$.paths['/api/v1/metrics/query'].get.responses['400']").exists())
        .andExpect(jsonPath("$.components.schemas.ProblemDetail.properties.detail").exists())
        .andExpect(
            jsonPath("$.components.schemas.ProblemDetail.properties.properties").doesNotExist())
        .andExpect(
            jsonPath("$.tags[*].name").value(containsInAnyOrder("Sensors", "Readings", "Metrics")));
  }

  /** The allowed values come from the domain enums: check every value reaches the spec. */
  @Test
  void specListsTheDomainsMetricsAndStatistics() throws Exception {
    var metrics = Arrays.stream(MetricType.values()).map(MetricType::apiName).toArray();
    var statistics = Arrays.stream(Statistic.values()).map(Statistic::apiName).toArray();
    mvc.perform(get("/v3/api-docs"))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/metrics/query'].get.parameters[?(@.name == 'metrics')].schema.items.enum[*]")
                .value(containsInAnyOrder(metrics)))
        .andExpect(
            jsonPath(
                    "$.paths['/api/v1/metrics/query'].get.parameters[?(@.name == 'statistic')].schema.enum[*]")
                .value(containsInAnyOrder(statistics)));
  }

  @Test
  void specRequiresAnApiKeyOnWritesOnly() throws Exception {
    mvc.perform(get("/v3/api-docs"))
        .andExpect(jsonPath("$.components.securitySchemes.apiKey.type").value("apiKey"))
        .andExpect(jsonPath("$.components.securitySchemes.apiKey.in").value("header"))
        .andExpect(jsonPath("$.components.securitySchemes.apiKey.name").value("X-API-Key"))
        .andExpect(jsonPath("$.paths['/api/v1/sensors'].post.security[0].apiKey").exists())
        .andExpect(jsonPath("$.paths['/api/v1/sensors'].post.responses['401']").exists())
        .andExpect(
            jsonPath("$.paths['/api/v1/sensors/{sensorId}/readings'].post.security[0].apiKey")
                .exists())
        .andExpect(jsonPath("$.paths['/api/v1/sensors'].get.security").doesNotExist())
        .andExpect(jsonPath("$.paths['/api/v1/metrics/query'].get.security").doesNotExist());
  }

  @Test
  void specContainsOnlyTheApi() throws Exception {
    mvc.perform(get("/v3/api-docs"))
        .andExpect(jsonPath("$.paths['/actuator/health']").doesNotExist());
  }

  /** Not a check: saves the spec for the release workflow (.github/workflows/release.yml). */
  @Test
  void writesTheSpecForReleases() throws Exception {
    var spec =
        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    var file = Path.of("build", "openapi", "openapi.json");
    Files.createDirectories(file.getParent());
    Files.writeString(file, spec);
  }

  @Test
  void swaggerUiIsServed() throws Exception {
    mvc.perform(get("/swagger-ui.html"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/swagger-ui/index.html"));
  }
}
