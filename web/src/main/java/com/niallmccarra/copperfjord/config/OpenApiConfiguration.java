package com.niallmccarra.copperfjord.config;

import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.statistic.Statistic;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The OpenAPI spec, served at {@code /v3/api-docs} with Swagger UI at {@code /swagger-ui.html}.
 *
 * <p>springdoc generates the paths, parameters and request and response schemas from the
 * controllers. This class adds what the code doesn't say, so the controllers carry no OpenAPI
 * annotations: tags and summaries, the real success status, the problem-detail error responses, and
 * the allowed metric and statistic names (taken from the domain enums, so they can't drift).
 */
@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

  private static final String PROBLEM_JSON = "application/problem+json";
  private static final String PROBLEM_SCHEMA = "ProblemDetail";
  private static final String API_KEY_SCHEME = "apiKey";

  @Bean
  OpenAPI copperfjordOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("copperfjord API")
                .version("v1")
                .description(
                    "Takes in weather readings from sensors and answers aggregate queries: min, max"
                        + " or average of temperature, humidity and wind speed, for chosen"
                        + " sensors over a date range. Errors are RFC 9457 problem details.")
                .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")))
        // Relative, so the spec works wherever the API is served and the published file doesn't
        // name the machine it was generated on.
        .servers(List.of(new Server().url("/")))
        .components(
            new Components()
                .addSecuritySchemes(
                    API_KEY_SCHEME,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.HEADER)
                        .name("X-API-Key")
                        .description("Required on writes. Reads need no key.")));
  }

  @Bean
  OpenApiCustomizer describeOperations() {
    return openApi -> {
      openApi.setTags(
          List.of(
              new Tag().name("Sensors").description("Register and look up sensors"),
              new Tag().name("Readings").description("Submit sensor readings"),
              new Tag().name("Metrics").description("Query statistics over readings")));
      openApi.getComponents().addSchemas(PROBLEM_SCHEMA, problemDetailSchema());

      operation(openApi, "/api/v1/sensors", PathItem::getPost)
          .tag("Sensors", "Register a sensor")
          .created("Registered", "Location", "URL of the new sensor")
          .requiresApiKey()
          .problem("400", "Missing fields, or coordinates out of range")
          .problem("409", "A sensor with this name already exists");

      operation(openApi, "/api/v1/sensors", PathItem::getGet).tag("Sensors", "List all sensors");

      operation(openApi, "/api/v1/sensors/{id}", PathItem::getGet)
          .tag("Sensors", "Get a sensor")
          .problem("404", "No sensor with this ID");

      operation(openApi, "/api/v1/sensors/{sensorId}/readings", PathItem::getPost)
          .tag("Readings", "Submit the readings a sensor took at one moment")
          .description(
              "All readings are stored or none are. A reading already stored for the same sensor,"
                  + " metric and time is counted in `duplicates`, not stored again, so retries are"
                  + " safe.")
          .createdOrOk(
              "At least one reading was stored", "Every reading was already stored (a retry)")
          .requiresApiKey()
          .problem(
              "400",
              "No offset on recordedAt, a time too far ahead of server time or too old, an unknown"
                  + " metric or a value out of range")
          .problem("404", "No sensor with this ID")
          .problem(
              "409",
              "A metric is already stored for this sensor and time with a different value. Nothing"
                  + " is stored");

      operation(openApi, "/api/v1/metrics/query", PathItem::getGet)
          .tag("Metrics", "Query a statistic per sensor and metric")
          .description(
              "One result per sensor and metric with readings in the range. `from` is inclusive"
                  + " and `to` exclusive. Without `from` and `to`, the last 24 hours. The range"
                  + " must be 1 to 31 days.")
          .allowedValues("metrics", Arrays.stream(MetricType.values()).map(MetricType::apiName))
          .allowedValues("statistic", Arrays.stream(Statistic.values()).map(Statistic::apiName))
          .problem("400", "An unknown metric or statistic, or an invalid range")
          .problem("404", "An unknown sensor ID");
    };
  }

  /**
   * Spring's {@code ProblemDetail}, as Jackson writes it: extra properties such as {@code sensorId}
   * are top-level fields.
   */
  private static Schema<?> problemDetailSchema() {
    return new ObjectSchema()
        .description(
            "RFC 9457 problem details. Some errors add fields: `sensorId` on 404, `name` on a"
                + " 409 for a sensor, `conflicts` (sensorId, metric, recordedAt, storedValue and"
                + " sentValue) on a 409 for readings, and `errors` (field and message) when"
                + " request body fields are invalid.")
        .addProperty("type", new StringSchema().format("uri"))
        .addProperty("title", new StringSchema())
        .addProperty("status", new IntegerSchema())
        .addProperty("detail", new StringSchema())
        .addProperty("instance", new StringSchema().format("uri"))
        .additionalProperties(true);
  }

  private static OperationDocs operation(
      OpenAPI openApi, String path, Function<PathItem, Operation> method) {
    var item = openApi.getPaths().get(path);
    var operation = item == null ? null : method.apply(item);
    if (operation == null) {
      throw new IllegalStateException("No operation to document at " + path);
    }
    return new OperationDocs(operation);
  }

  /** Adds documentation to one generated operation. */
  private record OperationDocs(Operation operation) {

    OperationDocs tag(String tag, String summary) {
      operation.setTags(List.of(tag));
      operation.setSummary(summary);
      return this;
    }

    OperationDocs description(String description) {
      operation.setDescription(description);
      return this;
    }

    /** Documents a 201 in place of the generated 200, for endpoints returning a ResponseEntity. */
    OperationDocs created(String description, String header, String headerDescription) {
      var responses = operation.getResponses();
      var ok = responses.remove("200");
      var created = ok == null ? new ApiResponse() : ok;
      created.description(description);
      created.addHeaderObject(
          header, new Header().description(headerDescription).schema(new StringSchema()));
      responses.addApiResponse("201", created);
      return this;
    }

    /**
     * Documents a 201 beside the generated 200, with the same body, for endpoints that return
     * either: 201 when something was created, 200 when nothing new was.
     */
    OperationDocs createdOrOk(String createdDescription, String okDescription) {
      var responses = operation.getResponses();
      var ok = responses.get("200");
      if (ok == null) {
        throw new IllegalStateException("No 200 response to document");
      }
      responses.addApiResponse(
          "201", new ApiResponse().description(createdDescription).content(ok.getContent()));
      ok.description(okDescription);
      return this;
    }

    /** Documents the API key requirement, and the 401 without a valid key. */
    OperationDocs requiresApiKey() {
      operation.addSecurityItem(new SecurityRequirement().addList(API_KEY_SCHEME));
      return problem("401", "No API key, or an invalid one, in the X-API-Key header");
    }

    OperationDocs problem(String status, String description) {
      var schema = new Schema<>().$ref("#/components/schemas/" + PROBLEM_SCHEMA);
      operation
          .getResponses()
          .addApiResponse(
              status,
              new ApiResponse()
                  .description(description)
                  .content(
                      new Content().addMediaType(PROBLEM_JSON, new MediaType().schema(schema))));
      return this;
    }

    /** Restricts a string parameter, or the items of a list parameter, to the given values. */
    OperationDocs allowedValues(String parameter, Stream<String> values) {
      var schema =
          operation.getParameters().stream()
              .filter(p -> p.getName().equals(parameter))
              .findFirst()
              .orElseThrow(
                  () -> new IllegalStateException("No parameter to document: " + parameter))
              .getSchema();
      @SuppressWarnings("unchecked") // the parameter is a String, or a List<String>
      var target = (Schema<String>) (schema.getItems() == null ? schema : schema.getItems());
      target.setEnum(values.toList());
      return this;
    }
  }
}
