package com.niallmccarra.copperfjord.controller;

import com.niallmccarra.copperfjord.dto.sensor.RegisterSensorRequest;
import com.niallmccarra.copperfjord.dto.sensor.SensorResponse;
import com.niallmccarra.copperfjord.model.sensor.Coordinates;
import com.niallmccarra.copperfjord.model.sensor.NewSensor;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.service.SensorRegistrationService;
import com.niallmccarra.copperfjord.service.SensorRetrievalService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Registers and lists sensors. Translates HTTP to use-case calls and nothing more. */
@RestController
@RequestMapping("/api/v1/sensors")
class SensorController {

  private final SensorRegistrationService sensorRegistrationService;
  private final SensorRetrievalService sensorRetrievalService;

  SensorController(
      SensorRegistrationService sensorRegistrationService,
      SensorRetrievalService sensorRetrievalService) {
    this.sensorRegistrationService = sensorRegistrationService;
    this.sensorRetrievalService = sensorRetrievalService;
  }

  /** Registers a sensor: 201 Created with a Location header pointing at the new sensor. */
  @PostMapping
  ResponseEntity<SensorResponse> register(@Valid @RequestBody RegisterSensorRequest request) {
    var sensor =
        sensorRegistrationService.register(
            new NewSensor(
                request.name(), new Coordinates(request.latitude(), request.longitude())));
    var location =
        ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(sensor.id().value())
            .toUri();
    return ResponseEntity.created(location).body(SensorResponse.from(sensor));
  }

  @GetMapping
  List<SensorResponse> list() {
    return sensorRetrievalService.all().stream().map(SensorResponse::from).toList();
  }

  @GetMapping("/{id}")
  SensorResponse get(@PathVariable long id) {
    return SensorResponse.from(sensorRetrievalService.byId(new SensorId(id)));
  }
}
