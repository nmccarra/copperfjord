package com.niallmccarra.copperfjord.model.sensor;

import java.time.Instant;
import java.util.Objects;

/** A stored sensor that reports weather readings. */
public record Sensor(SensorId id, String name, Coordinates location, Instant createdAt) {

  public Sensor {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(location, "location");
    Objects.requireNonNull(createdAt, "createdAt");
  }
}
