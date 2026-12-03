package com.niallmccarra.copperfjord.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

/** Binds the properties as Spring Boot does, without starting the application. */
class IngestionPropertiesTest {

  @Test
  void defaultsToFiveMinutesOfSkewAndSevenDaysOfAge() {
    var limits = bind(Map.of()).toLimits();

    assertThat(limits.maxClockSkew()).isEqualTo(Duration.ofMinutes(5));
    assertThat(limits.maxReadingAge()).isEqualTo(Duration.ofDays(7));
  }

  @Test
  void takesEachLimitFromConfiguration() {
    var limits =
        bind(Map.of(
                "copperfjord.ingestion.max-clock-skew", "30s",
                "copperfjord.ingestion.max-reading-age", "2d"))
            .toLimits();

    assertThat(limits.maxClockSkew()).isEqualTo(Duration.ofSeconds(30));
    assertThat(limits.maxReadingAge()).isEqualTo(Duration.ofDays(2));
  }

  private static IngestionProperties bind(Map<String, String> properties) {
    return new Binder(new MapConfigurationPropertySource(properties))
        .bindOrCreate("copperfjord.ingestion", IngestionProperties.class);
  }
}
