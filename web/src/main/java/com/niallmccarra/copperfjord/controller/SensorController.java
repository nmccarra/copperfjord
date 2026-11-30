package com.niallmccarra.copperfjord.controller;

import com.niallmccarra.copperfjord.model.Coordinates;
import com.niallmccarra.copperfjord.model.NewSensor;
import com.niallmccarra.copperfjord.model.SensorId;
import com.niallmccarra.copperfjord.service.FindSensors;
import com.niallmccarra.copperfjord.service.RegisterSensor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Registers and lists sensors. Translates HTTP to use-case calls and nothing more. */
@Tag(name = "Sensors", description = "Register and look up sensors")
@RestController
@RequestMapping("/api/v1/sensors")
class SensorController {

  private final RegisterSensor registerSensor;
  private final FindSensors findSensors;

  SensorController(RegisterSensor registerSensor, FindSensors findSensors) {
    this.registerSensor = registerSensor;
    this.findSensors = findSensors;
  }

  /** Registers a sensor: 201 Created with a Location header pointing at the new sensor. */
  @Operation(summary = "Register a sensor")
  @ApiResponse(
      responseCode = "201",
      description = "Registered",
      headers = @Header(name = "Location", description = "URL of the new sensor"))
  @ApiResponse(
      responseCode = "400",
      description = "Missing fields, or coordinates out of range",
      content =
          @Content(
              mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
              schema = @Schema(implementation = ProblemDetail.class)))
  @ApiResponse(
      responseCode = "409",
      description = "A sensor with this name already exists",
      content =
          @Content(
              mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
              schema = @Schema(implementation = ProblemDetail.class)))
  @PostMapping
  ResponseEntity<SensorResponse> register(@Valid @RequestBody RegisterSensorRequest request) {
    var sensor =
        registerSensor.register(
            new NewSensor(
                request.name(), new Coordinates(request.latitude(), request.longitude())));
    var location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(sensor.id().value())
            .toUri();
    return ResponseEntity.created(location).body(SensorResponse.from(sensor));
  }

  @Operation(summary = "List all sensors")
  @GetMapping
  List<SensorResponse> list() {
    return findSensors.all().stream().map(SensorResponse::from).toList();
  }

  @Operation(summary = "Get a sensor")
  @ApiResponse(responseCode = "200", description = "The sensor")
  @ApiResponse(
      responseCode = "404",
      description = "No sensor with this ID",
      content =
          @Content(
              mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE,
              schema = @Schema(implementation = ProblemDetail.class)))
  @GetMapping("/{id}")
  SensorResponse get(@PathVariable long id) {
    return SensorResponse.from(findSensors.byId(new SensorId(id)));
  }
}
