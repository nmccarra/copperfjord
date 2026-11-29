package com.niallmccarra.copperfjord.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MetricTypeTest {

  @Test
  void hasAUnitForEachMetric() {
    assertThat(MetricType.TEMPERATURE.unit()).isEqualTo("°C");
    assertThat(MetricType.HUMIDITY.unit()).isEqualTo("%");
    assertThat(MetricType.WIND_SPEED.unit()).isEqualTo("km/h");
  }

  @ParameterizedTest
  @CsvSource({
    "TEMPERATURE, 9.4, true",
    "TEMPERATURE, -60, true",
    "TEMPERATURE, 60.1, false",
    "HUMIDITY, 0, true",
    "HUMIDITY, 100, true",
    "HUMIDITY, 100.1, false",
    "HUMIDITY, -1, false",
    "WIND_SPEED, 0, true",
    "WIND_SPEED, -0.1, false",
  })
  void knowsWhichValuesArePlausible(MetricType type, double value, boolean plausible) {
    assertThat(type.isPlausible(value)).isEqualTo(plausible);
  }

  @Test
  void treatsNanAsImplausible() {
    for (var type : MetricType.values()) {
      assertThat(type.isPlausible(Double.NaN)).as(type.name()).isFalse();
    }
  }
}
