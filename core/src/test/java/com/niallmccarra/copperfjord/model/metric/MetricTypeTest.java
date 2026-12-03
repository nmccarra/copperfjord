package com.niallmccarra.copperfjord.model.metric;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.niallmccarra.copperfjord.exceptions.InvalidReadingException;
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
  void knowsWhichValuesAreValid(MetricType type, double value, boolean valid) {
    assertThat(type.isValid(value)).isEqualTo(valid);
  }

  @Test
  void hasALowercaseApiName() {
    assertThat(MetricType.WIND_SPEED.apiName()).isEqualTo("wind_speed");
  }

  @ParameterizedTest
  @CsvSource({"temperature, TEMPERATURE", "Humidity, HUMIDITY", "WIND_SPEED, WIND_SPEED"})
  void findsAMetricByNameIgnoringCase(String name, MetricType expected) {
    assertThat(MetricType.fromName(name)).isEqualTo(expected);
  }

  @Test
  void rejectsAnUnknownNameListingTheValidOnes() {
    assertThatExceptionOfType(InvalidReadingException.class)
        .isThrownBy(() -> MetricType.fromName("pressure"))
        .withMessage(
            "Unknown metric 'pressure'; expected one of temperature, humidity, wind_speed");
  }

  @Test
  void treatsNanAsInvalid() {
    for (var type : MetricType.values()) {
      assertThat(type.isValid(Double.NaN)).as(type.name()).isFalse();
    }
  }
}
