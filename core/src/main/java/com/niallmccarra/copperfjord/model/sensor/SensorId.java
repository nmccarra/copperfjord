package com.niallmccarra.copperfjord.model.sensor;

import com.niallmccarra.copperfjord.exceptions.InvalidSensorException;

/** Identifies a sensor. A distinct type, so a sensor ID can't be confused with any other number. */
public record SensorId(long value) {

  public SensorId {
    if (value <= 0) {
      throw new InvalidSensorException("Sensor ID must be positive, was " + value);
    }
  }
}
