package com.niallmccarra.copperfjord.model.reading;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import com.niallmccarra.copperfjord.exceptions.InvalidReadingException;
import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class MetricReadingTest {

  private static final SensorId SENSOR = new SensorId(1);
  private static final Instant NOON = Instant.parse("2026-11-28T12:00:00Z");

  @Test
  void holdsAValidReading() {
    var reading = new MetricReading(SENSOR, MetricType.TEMPERATURE, 9.4, NOON);

    assertThat(reading.type()).isEqualTo(MetricType.TEMPERATURE);
    assertThat(reading.value()).isEqualTo(9.4);
    assertThat(reading.recordedAt()).isEqualTo(NOON);
  }

  @Test
  void rejectsAnInvalidValueWithTheRangeInTheMessage() {
    assertThatExceptionOfType(InvalidReadingException.class)
        .isThrownBy(() -> new MetricReading(SENSOR, MetricType.HUMIDITY, 140, NOON))
        .withMessage("HUMIDITY must be between 0.0 and 100.0 %, was 140.0");
  }

  @Test
  void rejectsMissingFields() {
    assertThatNullPointerException()
        .isThrownBy(() -> new MetricReading(null, MetricType.TEMPERATURE, 9.4, NOON));
    assertThatNullPointerException().isThrownBy(() -> new MetricReading(SENSOR, null, 9.4, NOON));
    assertThatNullPointerException()
        .isThrownBy(() -> new MetricReading(SENSOR, MetricType.TEMPERATURE, 9.4, null));
  }
}
