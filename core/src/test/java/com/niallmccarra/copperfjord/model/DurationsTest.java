package com.niallmccarra.copperfjord.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class DurationsTest {

  @Test
  void describesEachNonZeroPartWithItsUnit() {
    assertThat(Durations.describe(Duration.ofDays(7))).isEqualTo("7 days");
    assertThat(Durations.describe(Duration.ofMinutes(5))).isEqualTo("5 minutes");
    assertThat(Durations.describe(Duration.ofHours(51).plusSeconds(1)))
        .isEqualTo("2 days 3 hours 1 second");
  }

  @Test
  void describesZeroAsSeconds() {
    assertThat(Durations.describe(Duration.ZERO)).isEqualTo("0 seconds");
  }
}
