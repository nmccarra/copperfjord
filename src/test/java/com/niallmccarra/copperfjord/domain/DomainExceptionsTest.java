package com.niallmccarra.copperfjord.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class DomainExceptionsTest {

  @Test
  void sensorNotFoundCarriesTheIdAndNamesItInTheMessage() {
    var exception = new SensorNotFoundException(new SensorId(42));

    assertThat(exception.sensorId()).isEqualTo(new SensorId(42));
    assertThat(exception).hasMessage("No sensor with ID 42");
  }

  /** The web adapter maps the base type to 400, so every rule violation must extend it. */
  @Test
  void invalidSensorsAndReadingsAreDomainValidationExceptions() {
    var invalidSensor = catchThrowable(() -> new Coordinates(91, 0));
    var invalidReading =
        catchThrowable(() ->
            new MetricReading(
                new SensorId(1), MetricType.HUMIDITY, 140, Instant.parse("2026-11-28T12:00:00Z")));

    assertThat(invalidSensor).isInstanceOf(DomainValidationException.class);
    assertThat(invalidReading).isInstanceOf(DomainValidationException.class);
  }
}
