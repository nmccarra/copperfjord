package com.niallmccarra.copperfjord.model.statistic;

import com.niallmccarra.copperfjord.exceptions.InvalidQueryException;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/** The statistic a metrics query computes over the readings in its date range. */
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
