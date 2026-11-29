package com.niallmccarra.copperfjord.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SensorIdTest {

  @Test
  void holdsAPositiveValue() {
    assertThat(new SensorId(42).value()).isEqualTo(42);
  }

  @Test
  void isEqualByValue() {
    assertThat(new SensorId(7)).isEqualTo(new SensorId(7));
  }

  @ParameterizedTest
  @ValueSource(longs = {0, -1})
  void rejectsZeroAndNegativeValues(long value) {
    assertThatExceptionOfType(InvalidSensorException.class).isThrownBy(() -> new SensorId(value));
  }
}
