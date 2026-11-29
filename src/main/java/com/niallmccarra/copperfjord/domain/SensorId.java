package com.niallmccarra.copperfjord.domain;

/** Identifies a sensor. A distinct type, so a sensor ID can't be confused with any other number. */
public record SensorId(long value) {

  public SensorId {
    if (value <= 0) {
      throw new IllegalArgumentException("Sensor ID must be positive, was " + value);
    }
  }
}
