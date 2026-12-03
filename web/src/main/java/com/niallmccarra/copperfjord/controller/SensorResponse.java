package com.niallmccarra.copperfjord.controller;

import com.niallmccarra.copperfjord.model.sensor.Sensor;
import java.time.Instant;

/** A sensor as the API returns it. Separate from the domain so the contract can evolve alone. */
record SensorResponse(long id, String name, double latitude, double longitude, Instant createdAt) {

  static SensorResponse from(Sensor sensor) {
    return new SensorResponse(
        sensor.id().value(),
        sensor.name(),
        sensor.location().latitude(),
        sensor.location().longitude(),
        sensor.createdAt());
  }
}
