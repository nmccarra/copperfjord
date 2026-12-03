package com.niallmccarra.copperfjord.model;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Formats durations for error messages. */
public final class Durations {

  private Durations() {}

  /** A readable length, for example "40 days", "2 days 3 hours" or "5 minutes". */
  public static String describe(Duration length) {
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
}
