package com.niallmccarra.copperfjord.exceptions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.reading.ReadingConflict;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConflictingReadingExceptionTest {

  private static final Instant NOON = Instant.parse("2026-11-28T12:00:00Z");

  @Test
  void describesEveryConflict() {
    var exception =
        new ConflictingReadingException(
            List.of(
                new ReadingConflict(new SensorId(1), MetricType.TEMPERATURE, NOON, 9.4, 10.1),
                new ReadingConflict(new SensorId(1), MetricType.WIND_SPEED, NOON, 22, 30)));

    assertThat(exception)
        .hasMessage(
            "Already stored with a different value: temperature for sensor 1 at"
                + " 2026-11-28T12:00:00Z (stored 9.4, sent 10.1); wind_speed for sensor 1 at"
                + " 2026-11-28T12:00:00Z (stored 22.0, sent 30.0)");
    assertThat(exception.conflicts()).hasSize(2);
  }

  @Test
  void requiresAConflict() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new ConflictingReadingException(List.of()));
  }
}
