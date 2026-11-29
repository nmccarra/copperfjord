package com.niallmccarra.copperfjord.adapter.in.web;

import com.niallmccarra.copperfjord.application.FindSensors;
import com.niallmccarra.copperfjord.application.RegisterSensor;
import com.niallmccarra.copperfjord.domain.Coordinates;
import com.niallmccarra.copperfjord.domain.NewSensor;
import com.niallmccarra.copperfjord.domain.SensorId;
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

  private final RegisterSensor registerSensor;
  private final FindSensors findSensors;

  SensorController(RegisterSensor registerSensor, FindSensors findSensors) {
    this.registerSensor = registerSensor;
    this.findSensors = findSensors;
  }

  /** Registers a sensor: 201 Created with a Location header pointing at the new sensor. */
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

  @GetMapping
  List<SensorResponse> list() {
    return findSensors.all().stream().map(SensorResponse::from).toList();
  }

  @GetMapping("/{id}")
  SensorResponse get(@PathVariable long id) {
    return SensorResponse.from(findSensors.byId(new SensorId(id)));
  }
}
