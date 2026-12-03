package com.niallmccarra.copperfjord.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class IngestionLimitsTest {

  @Test
  void allowsNoClockSkew() {
    var limits = new IngestionLimits(Duration.ZERO, Duration.ofDays(7));

    assertThat(limits.maxClockSkew()).isZero();
  }

  @Test
  void rejectsANegativeClockSkew() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new IngestionLimits(Duration.ofMinutes(-5), Duration.ofDays(7)))
        .withMessage("maxClockSkew can't be negative, was 5 minutes");
  }

  @Test
  void rejectsAMaximumAgeThatIsntPositive() {
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new IngestionLimits(Duration.ofMinutes(5), Duration.ZERO));
    assertThatIllegalArgumentException()
        .isThrownBy(() -> new IngestionLimits(Duration.ofMinutes(5), Duration.ofDays(-1)));
  }

  @Test
  void requiresBothLimits() {
    assertThatNullPointerException()
        .isThrownBy(() -> new IngestionLimits(null, Duration.ofDays(7)));
    assertThatNullPointerException()
        .isThrownBy(() -> new IngestionLimits(Duration.ofMinutes(5), null));
  }
}
