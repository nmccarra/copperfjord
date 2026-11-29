package com.niallmccarra.copperfjord.domain;

import java.util.Objects;

/** A sensor that hasn't been stored yet, so it has no ID. */
public record NewSensor(String name, Coordinates location) {

  public static final int MAX_NAME_LENGTH = 100;

  public NewSensor {
    Objects.requireNonNull(name, "name");
    Objects.requireNonNull(location, "location");
    name = name.strip();
    if (name.isEmpty()) {
      throw new IllegalArgumentException("Sensor name must not be blank");
    }
    if (name.length() > MAX_NAME_LENGTH) {
      throw new IllegalArgumentException(
          "Sensor name must be at most " + MAX_NAME_LENGTH + " characters");
    }
  }
}
