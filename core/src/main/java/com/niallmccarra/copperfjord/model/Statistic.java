package com.niallmccarra.copperfjord.model;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * The statistic a metrics query computes over the readings in its date range. There's no sum: none
 * of the metrics is additive, so a sum of temperatures or humidity means nothing.
 */
public enum Statistic {
  MIN,
  MAX,
  AVG;

  /** The name clients use for this statistic, for example {@code avg}. */
  public String apiName() {
    return name().toLowerCase(Locale.ROOT);
  }

  /**
   * The statistic with the given client-facing name, ignoring case.
   *
   * @throws InvalidQueryException if no statistic has that name
   */
  public static Statistic fromName(String name) {
    return Arrays.stream(values())
        .filter(statistic -> statistic.apiName().equalsIgnoreCase(name))
        .findFirst()
        .orElseThrow(() ->
            new InvalidQueryException(
                "Unknown statistic '%s'; expected one of %s"
                    .formatted(
                        name,
                        Arrays.stream(values())
                            .map(Statistic::apiName)
                            .collect(Collectors.joining(", ")))));
  }
}
