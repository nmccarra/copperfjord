package com.niallmccarra.copperfjord.exceptions;

import com.niallmccarra.copperfjord.model.sensor.SensorId;

/** No sensor exists with the given ID. The web adapter returns 404 Not Found. */
public class SensorNotFoundException extends RuntimeException {

  private final SensorId sensorId;

  public SensorNotFoundException(SensorId sensorId) {
    super("No sensor with ID " + sensorId.value());
    this.sensorId = sensorId;
  }

  public SensorId sensorId() {
    return sensorId;
  }
}
