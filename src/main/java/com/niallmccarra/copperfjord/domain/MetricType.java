package com.niallmccarra.copperfjord.domain;

/**
 * The kinds of weather metric a sensor can report, each with its unit and the range of values
 * considered valid. Readings outside the range are rejected as sensor faults.
 */
public enum MetricType {
  TEMPERATURE("°C", -60, 60),
  HUMIDITY("%", 0, 100),
  WIND_SPEED("km/h", 0, 400);

  private final String unit;
  private final double min;
  private final double max;

  MetricType(String unit, double min, double max) {
    this.unit = unit;
    this.min = min;
    this.max = max;
  }

  public String unit() {
    return unit;
  }

  public double min() {
    return min;
  }

  public double max() {
    return max;
  }

  /** Whether a value is a valid reading for this metric. */
  public boolean isValid(double value) {
    return value >= min && value <= max;
  }
}
