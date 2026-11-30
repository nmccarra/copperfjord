package com.niallmccarra.copperfjord.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The title and description of the OpenAPI spec. springdoc generates the paths and schemas from the
 * controllers; this adds only what the code can't say. The spec is served at {@code /v3/api-docs}
 * and Swagger UI at {@code /swagger-ui.html}.
 */
@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

  @Bean
  OpenAPI copperfjordOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("copperfjord API")
                .version("v1")
                .description(
                    "Takes in weather readings from sensors and answers aggregate queries: min, max,"
                        + " sum or average of temperature, humidity and wind speed, for chosen"
                        + " sensors over a date range. Errors are RFC 9457 problem details.")
                .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")))
        // Relative, so the spec works wherever the API is served and the published file doesn't
        // name the machine it was generated on.
        .servers(List.of(new Server().url("/")));
  }

  /**
   * Corrects the generated {@code ProblemDetail} schema. Spring's {@code properties} map is written
   * as top-level fields, not as a nested {@code properties} object, so document it that way.
   */
  @Bean
  OpenApiCustomizer problemDetailSchema() {
    return openApi -> {
      var schemas = openApi.getComponents().getSchemas();
      var problem = schemas == null ? null : schemas.get("ProblemDetail");
      if (problem == null) {
        return;
      }
      problem.getProperties().remove("properties");
      problem.setAdditionalProperties(true);
      problem.setDescription(
          "RFC 9457 problem details. Some errors add fields: `sensorId` on 404, `name` on 409, and"
              + " `errors` (field and message) when request body fields are invalid.");
    };
  }
}
