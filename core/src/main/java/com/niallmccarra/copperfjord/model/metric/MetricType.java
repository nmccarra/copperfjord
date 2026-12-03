package com.niallmccarra.copperfjord.model.metric;

import com.niallmccarra.copperfjord.exceptions.InvalidReadingException;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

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

  /** The name clients use for this metric, for example {@code wind_speed}. */
  public String apiName() {
    return name().toLowerCase(Locale.ROOT);
  }

  /**
   * The metric with the given client-facing name, ignoring case.
   *
   * @throws InvalidReadingException if no metric has that name
   */
  public static MetricType fromName(String name) {
    return Arrays.stream(values())
        .filter(type -> type.apiName().equalsIgnoreCase(name))
        .findFirst()
        .orElseThrow(() ->
            new InvalidReadingException(
                "Unknown metric '%s'; expected one of %s"
                    .formatted(
                        name,
                        Arrays.stream(values())
                            .map(MetricType::apiName)
                            .collect(Collectors.joining(", ")))));
  }
}
