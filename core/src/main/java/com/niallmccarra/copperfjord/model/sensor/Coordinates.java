package com.niallmccarra.copperfjord.model.sensor;

import com.niallmccarra.copperfjord.exceptions.InvalidSensorException;

/** A position on Earth in decimal degrees. */
public record Coordinates(double latitude, double longitude) {

  public Coordinates {
    if (!(latitude >= -90 && latitude <= 90)) {
      throw new InvalidSensorException("Latitude must be between -90 and 90, was " + latitude);
    }
    if (!(longitude >= -180 && longitude <= 180)) {
      throw new InvalidSensorException("Longitude must be between -180 and 180, was " + longitude);
    }
  }
}
