package com.niallmccarra.copperfjord.fixtures;

import static org.assertj.core.api.Assertions.assertThat;

import com.niallmccarra.copperfjord.persistence.TestcontainersConfiguration;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Same configuration as {@link FixtureLoaderIntegrationTest}, so it shares that context and its
 * loaded sensors. Transactional, so the live readings it adds are rolled back and don't change the
 * loader test's counts.
 */
@SpringBootTest(properties = "fixtures.history-days=2")
@ActiveProfiles("fixtures")
@Import(TestcontainersConfiguration.class)
@Transactional
class LiveReadingsIntegrationTest {

  @Autowired private LiveReadings liveReadings;
  @Autowired private JdbcTemplate jdbc;

  @Test
  void addsOneReadingPerMetricForEachGalwaySensorAtTheCurrentQuarterHour() {
    var quarterHour = FixtureLoader.alignToInterval(Instant.now(), Duration.ofMinutes(15));
    jdbc.update("DELETE FROM metric_reading WHERE recorded_at = ?", utc(quarterHour));

    liveReadings.addLiveReadings();

    Integer added =
        jdbc.queryForObject(
            "SELECT count(*) FROM metric_reading WHERE recorded_at = ?",
            Integer.class,
            utc(quarterHour));
    assertThat(added).isEqualTo(GalwaySensor.ALL.size() * 3);
  }

  private static OffsetDateTime utc(Instant instant) {
    return instant.atOffset(ZoneOffset.UTC);
  }
}
