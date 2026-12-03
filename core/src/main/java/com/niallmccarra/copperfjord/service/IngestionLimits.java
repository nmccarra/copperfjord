package com.niallmccarra.copperfjord.service;

import com.niallmccarra.copperfjord.model.Durations;
import java.time.Duration;
import java.util.Objects;

/**
 * How far a reading's time may be from server time.
 *
 * @param maxClockSkew how far ahead of server time a reading may be, to allow for sensor clocks
 *     that run fast. Further ahead, the reading is rejected as being in the future.
 * @param maxReadingAge how old a reading may be. Older readings are rejected: they would change
 *     results long since cached, and any rollups computed from them.
 */
public record IngestionLimits(Duration maxClockSkew, Duration maxReadingAge) {

  public IngestionLimits {
    Objects.requireNonNull(maxClockSkew, "maxClockSkew");
    Objects.requireNonNull(maxReadingAge, "maxReadingAge");
    if (maxClockSkew.isNegative()) {
      throw new IllegalArgumentException(
          "maxClockSkew can't be negative, was " + Durations.describe(maxClockSkew.abs()));
    }
    if (maxReadingAge.isNegative() || maxReadingAge.isZero()) {
      throw new IllegalArgumentException("maxReadingAge must be positive, was " + maxReadingAge);
    }
  }
}
