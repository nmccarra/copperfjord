package com.niallmccarra.copperfjord.model;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The period a metrics query covers: {@code from} inclusive, {@code to} exclusive, so consecutive
 * ranges never count a reading twice. Between one day and 31 days long.
 */
public record DateRange(Instant from, Instant to) {

  public static final Duration MIN_LENGTH = Duration.ofDays(1);
  public static final Duration MAX_LENGTH = Duration.ofDays(31);

  public DateRange {
    if (from == null || to == null) {
      throw new InvalidDateRangeException("Both 'from' and 'to' are required");
    }
    if (!from.isBefore(to)) {
      throw new InvalidDateRangeException("'from' must be before 'to'");
    }
    var length = Duration.between(from, to);
    if (length.compareTo(MIN_LENGTH) < 0 || length.compareTo(MAX_LENGTH) > 0) {
      throw new InvalidDateRangeException(
          "The date range must be between 1 and 31 days, was %s".formatted(describe(length)));
    }
  }

  /** A readable length for error messages, for example "40 days" or "2 days 3 hours". */
  private static String describe(Duration length) {
    var parts = new ArrayList<String>();
    addPart(parts, length.toDays(), "day");
    addPart(parts, length.toHoursPart(), "hour");
    addPart(parts, length.toMinutesPart(), "minute");
    addPart(parts, length.toSecondsPart(), "second");
    return parts.isEmpty() ? "0 seconds" : String.join(" ", parts);
  }

  private static void addPart(List<String> parts, long amount, String unit) {
    if (amount > 0) {
      parts.add(amount + " " + unit + (amount == 1 ? "" : "s"));
    }
  }

  /** The "latest data" default: the day leading up to {@code now}. */
  public static DateRange lastDayBefore(Instant now) {
    return new DateRange(now.minus(MIN_LENGTH), now);
  }

  /**
   * The range from optional bounds: both given, or neither for the latest day.
   *
   * @throws InvalidDateRangeException if only one bound is given, or the range breaks a rule
   */
  public static DateRange ofOptional(Instant from, Instant to, Instant now) {
    if (from == null && to == null) {
      return lastDayBefore(now);
    }
    if (from == null || to == null) {
      throw new InvalidDateRangeException("'from' and 'to' must be given together");
    }
    return new DateRange(from, to);
  }
}
