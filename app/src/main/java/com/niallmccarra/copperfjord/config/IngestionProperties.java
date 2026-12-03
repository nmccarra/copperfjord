package com.niallmccarra.copperfjord.config;

import com.niallmccarra.copperfjord.service.IngestionLimits;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Limits on reading times, under {@code copperfjord.ingestion}. Set per deployment, since the right
 * values depend on the sensors' hardware and how long they buffer readings while offline.
 *
 * @param maxClockSkew how far ahead of server time a reading may be
 * @param maxReadingAge how old a reading may be
 */
@ConfigurationProperties("copperfjord.ingestion")
record IngestionProperties(
    @DefaultValue("5m") Duration maxClockSkew, @DefaultValue("7d") Duration maxReadingAge) {

  /** The limits for the use case, which checks they make sense. */
  IngestionLimits toLimits() {
    return new IngestionLimits(maxClockSkew, maxReadingAge);
  }
}
