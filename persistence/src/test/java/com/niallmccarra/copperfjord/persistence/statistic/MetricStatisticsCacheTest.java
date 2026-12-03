package com.niallmccarra.copperfjord.persistence.statistic;

import static org.assertj.core.api.Assertions.assertThat;

import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.reading.MetricReading;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.model.statistic.DateRange;
import com.niallmccarra.copperfjord.model.statistic.MetricQuery;
import com.niallmccarra.copperfjord.model.statistic.MetricStatistic;
import com.niallmccarra.copperfjord.model.statistic.Statistic;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/** The cache on its own: what's cached, how keys match, and what a reading evicts. */
class MetricStatisticsCacheTest {

  private static final Instant NOW = Instant.parse("2026-11-30T12:00:00Z");
  private static final Duration LATENESS = Duration.ofHours(1);
  private static final SensorId SENSOR_1 = new SensorId(1);
  private static final SensorId SENSOR_2 = new SensorId(2);
  private static final DateRange LAST_WEEK =
      new DateRange(Instant.parse("2026-11-16T00:00:00Z"), Instant.parse("2026-11-23T00:00:00Z"));

  private final MetricStatisticsCache cache =
      new MetricStatisticsCache(
          new MetricStatisticsCacheProperties(LATENESS, Duration.ofHours(1), 100),
          Clock.fixed(NOW, ZoneOffset.UTC));

  /** Counts how often the cache falls through to the database. */
  private final AtomicInteger computed = new AtomicInteger();

  private final Function<MetricQuery, List<MetricStatistic>> database =
      query -> {
        computed.incrementAndGet();
        return List.of(new MetricStatistic(SENSOR_1, MetricType.TEMPERATURE, 9.5, 4));
      };

  @Test
  void repeatsOfAQueryAreServedFromTheCache() {
    var query = query(Set.of(SENSOR_1), LAST_WEEK);

    var first = cache.get(query, database);
    var second = cache.get(query, database);

    assertThat(second).isEqualTo(first);
    assertThat(computed).hasValue(1);
  }

  @Test
  void theSameQueryInAnotherOrderIsTheSameEntry() {
    var sensorsOneTwo = new LinkedHashSet<>(List.of(SENSOR_1, SENSOR_2));
    var sensorsTwoOne = new LinkedHashSet<>(List.of(SENSOR_2, SENSOR_1));
    var metricsAb = new LinkedHashSet<>(List.of(MetricType.TEMPERATURE, MetricType.HUMIDITY));
    var metricsBa = new LinkedHashSet<>(List.of(MetricType.HUMIDITY, MetricType.TEMPERATURE));

    cache.get(new MetricQuery(sensorsOneTwo, metricsAb, Statistic.AVG, LAST_WEEK), database);
    cache.get(new MetricQuery(sensorsTwoOne, metricsBa, Statistic.AVG, LAST_WEEK), database);

    assertThat(computed).hasValue(1);
  }

  @Test
  void aDifferentStatisticIsADifferentEntry() {
    var sensors = Set.of(SENSOR_1);
    var metrics = Set.of(MetricType.TEMPERATURE);

    cache.get(new MetricQuery(sensors, metrics, Statistic.AVG, LAST_WEEK), database);
    cache.get(new MetricQuery(sensors, metrics, Statistic.MAX, LAST_WEEK), database);

    assertThat(computed).hasValue(2);
  }

  @Test
  void rangesEndingInsideTheLatenessWindowAreNotCached() {
    var endsHalfAnHourAgo =
        new DateRange(NOW.minus(Duration.ofDays(1)).minusSeconds(1800), NOW.minusSeconds(1800));
    var query = query(Set.of(SENSOR_1), endsHalfAnHourAgo);

    cache.get(query, database);
    cache.get(query, database);

    assertThat(computed).hasValue(2);
  }

  @Test
  void theLatestDayIsNotCached() {
    var query = query(Set.of(SENSOR_1), DateRange.lastDayBefore(NOW));

    cache.get(query, database);
    cache.get(query, database);

    assertThat(computed).hasValue(2);
  }

  @Test
  void aLateReadingEvictsTheSensorsEntriesCoveringItsTime() {
    var query = query(Set.of(SENSOR_1), LAST_WEEK);
    cache.get(query, database);

    cache.evict(List.of(reading(SENSOR_1, Instant.parse("2026-11-20T08:00:00Z"))));
    cache.get(query, database);

    assertThat(computed).hasValue(2);
  }

  @Test
  void aLateReadingEvictsQueriesOverEverySensor() {
    var query = query(Set.of(), LAST_WEEK);
    cache.get(query, database);

    cache.evict(List.of(reading(SENSOR_2, Instant.parse("2026-11-20T08:00:00Z"))));
    cache.get(query, database);

    assertThat(computed).hasValue(2);
  }

  @Test
  void aReadingForAnotherSensorLeavesTheEntry() {
    var query = query(Set.of(SENSOR_1), LAST_WEEK);
    cache.get(query, database);

    cache.evict(List.of(reading(SENSOR_2, Instant.parse("2026-11-20T08:00:00Z"))));
    cache.get(query, database);

    assertThat(computed).hasValue(1);
  }

  @Test
  void aReadingOutsideTheRangeLeavesTheEntry() {
    var query = query(Set.of(SENSOR_1), LAST_WEEK);
    cache.get(query, database);

    // `to` is exclusive, so a reading exactly at the end of the range isn't in it. Separate calls:
    // together, their span would cover the range.
    cache.evict(List.of(reading(SENSOR_1, LAST_WEEK.to())));
    cache.evict(List.of(reading(SENSOR_1, LAST_WEEK.from().minusSeconds(1))));
    cache.get(query, database);

    assertThat(computed).hasValue(1);
  }

  @Test
  void aBulkInsertSpanningTheRangeEvicts() {
    var query = query(Set.of(SENSOR_1), LAST_WEEK);
    cache.get(query, database);

    // Neither reading is inside the range, but the span between them covers it.
    cache.evict(
        List.of(
            reading(SENSOR_1, LAST_WEEK.from().minus(Duration.ofDays(1))),
            reading(SENSOR_1, LAST_WEEK.to().plus(Duration.ofDays(1)))));
    cache.get(query, database);

    assertThat(computed).hasValue(2);
  }

  @Test
  void aQueryRunningDuringAnEvictionDoesNotKeepItsResult() throws Exception {
    var query = query(Set.of(SENSOR_1), LAST_WEEK);

    // The query reads the old data, then a late reading is stored and evicts before it returns.
    whileComputing(
        query,
        () -> cache.evict(List.of(reading(SENSOR_1, Instant.parse("2026-11-20T08:00:00Z")))));
    cache.get(query, database);

    assertThat(computed).hasValue(2);
  }

  @Test
  void anOnTimeReadingDuringAQueryLetsItKeepItsResult() throws Exception {
    var query = query(Set.of(SENSOR_1), LAST_WEEK);

    whileComputing(query, () -> cache.evict(List.of(reading(SENSOR_1, NOW.minusSeconds(600)))));
    cache.get(query, database);

    assertThat(computed).hasValue(1);
  }

  @Test
  void aReadingInsideTheLatenessWindowIsNeverMissingFromAResult() {
    // Fails if ranges like this become cacheable while evict still ignores readings this recent.
    var endsHalfAnHourAgo =
        new DateRange(NOW.minus(Duration.ofDays(2)), NOW.minus(Duration.ofMinutes(30)));
    var query = query(Set.of(SENSOR_1), endsHalfAnHourAgo);
    cache.get(query, database);

    cache.evict(List.of(reading(SENSOR_1, NOW.minus(Duration.ofMinutes(45)))));
    cache.get(query, database);

    assertThat(computed).hasValue(2);
  }

  @Test
  void aReadingJustBeforeTheCutoffEvicts() {
    var cutoff = NOW.minus(LATENESS);
    var endsAtTheCutoff = new DateRange(cutoff.minus(Duration.ofDays(2)), cutoff.minusSeconds(1));
    var query = query(Set.of(SENSOR_1), endsAtTheCutoff);
    cache.get(query, database);

    cache.evict(List.of(reading(SENSOR_1, cutoff.minusSeconds(2))));
    cache.get(query, database);

    assertThat(computed).hasValue(2);
  }

  /** Runs {@code meanwhile} after {@code query} has started computing and before it returns. */
  private void whileComputing(MetricQuery query, Runnable meanwhile) throws Exception {
    var started = new CountDownLatch(1);
    var finish = new CountDownLatch(1);
    Function<MetricQuery, List<MetricStatistic>> slowDatabase =
        q -> {
          started.countDown();
          try {
            finish.await();
          } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
          }
          return database.apply(q);
        };
    var running = CompletableFuture.supplyAsync(() -> cache.get(query, slowDatabase));
    started.await();
    meanwhile.run();
    finish.countDown();
    running.get();
  }

  private static MetricQuery query(Set<SensorId> sensors, DateRange range) {
    return new MetricQuery(sensors, Set.of(MetricType.TEMPERATURE), Statistic.AVG, range);
  }

  private static MetricReading reading(SensorId sensor, Instant recordedAt) {
    return new MetricReading(sensor, MetricType.TEMPERATURE, 7.0, recordedAt);
  }
}
