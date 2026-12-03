package com.niallmccarra.copperfjord.model.statistic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.niallmccarra.copperfjord.exceptions.InvalidDateRangeException;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class DateRangeTest {

  private static final Instant NOON = Instant.parse("2026-11-28T12:00:00Z");

  @Test
  void acceptsExactlyOneDay() {
    var range = new DateRange(NOON, NOON.plus(Duration.ofDays(1)));

    assertThat(range.from()).isEqualTo(NOON);
  }

  @Test
  void acceptsExactly31Days() {
    new DateRange(NOON, NOON.plus(Duration.ofDays(31)));
  }

  @Test
  void rejectsLessThanOneDay() {
    assertThatExceptionOfType(InvalidDateRangeException.class)
        .isThrownBy(() -> new DateRange(NOON, NOON.plus(Duration.ofHours(23))))
        .withMessage("The date range must be between 1 and 31 days, was 23 hours");
  }

  @Test
  void rejectsMoreThan31Days() {
    assertThatExceptionOfType(InvalidDateRangeException.class)
        .isThrownBy(() -> new DateRange(NOON, NOON.plus(Duration.ofDays(31)).plusSeconds(1)))
        .withMessage("The date range must be between 1 and 31 days, was 31 days 1 second");
  }

  @Test
  void rejectsFromAfterTo() {
    assertThatExceptionOfType(InvalidDateRangeException.class)
        .isThrownBy(() -> new DateRange(NOON.plus(Duration.ofDays(2)), NOON))
        .withMessage("'from' must be before 'to'");
  }

  @Test
  void defaultsToTheDayBeforeNowWhenNoBoundsAreGiven() {
    var range = DateRange.ofOptional(null, null, NOON);

    assertThat(range).isEqualTo(new DateRange(NOON.minus(Duration.ofDays(1)), NOON));
  }

  @Test
  void requiresBothBoundsTogether() {
    assertThatExceptionOfType(InvalidDateRangeException.class)
        .isThrownBy(() -> DateRange.ofOptional(NOON, null, NOON))
        .withMessage("'from' and 'to' must be given together");
    assertThatExceptionOfType(InvalidDateRangeException.class)
        .isThrownBy(() -> DateRange.ofOptional(null, NOON, NOON));
  }

  @Test
  void usesBothBoundsWhenGiven() {
    var to = NOON.plus(Duration.ofDays(7));

    assertThat(DateRange.ofOptional(NOON, to, Instant.EPOCH)).isEqualTo(new DateRange(NOON, to));
  }
}
