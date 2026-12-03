package com.niallmccarra.copperfjord.persistence.statistic;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.niallmccarra.copperfjord.model.reading.MetricReading;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.model.statistic.DateRange;
import com.niallmccarra.copperfjord.model.statistic.MetricQuery;
import com.niallmccarra.copperfjord.model.statistic.MetricStatistic;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Caches metric statistics in process with Caffeine, keyed on the {@link MetricQuery}. The query
 * holds its sensors and metrics as sets, so the same query written in a different order is the same
 * key.
 *
 * <p>Only ranges that ended more than the lateness window ago are cached: results for recent ranges
 * still change as readings arrive. A reading that arrives later than that evicts the entries it
 * affects. Caffeine is used directly, rather than through Spring's cache abstraction, because
 * eviction picks entries by sensor and time, and Spring's {@code Cache} can only evict by exact
 * key.
 */
@Component
@EnableConfigurationProperties(MetricStatisticsCacheProperties.class)
public class MetricStatisticsCache {

  private final Cache<MetricQuery, List<MetricStatistic>> cache;
  private final MetricStatisticsCacheProperties properties;
  private final Clock clock;

  /** How many times {@link #evict} has run, whether or not it removed anything. */
  private final AtomicLong evictionRuns = new AtomicLong();

  MetricStatisticsCache(MetricStatisticsCacheProperties properties, Clock clock) {
    this.cache =
        Caffeine.newBuilder()
            .maximumSize(properties.maximumSize())
            .expireAfterWrite(properties.ttl())
            .build();
    this.properties = properties;
    this.clock = clock;
  }

  /**
   * The cached result for the query, or {@code compute}'s result, cached if the range allows. If a
   * cleanup ran meanwhile, the result may predate a reading it should include, so it isn't kept.
   */
  List<MetricStatistic> get(
      MetricQuery query, Function<MetricQuery, List<MetricStatistic>> compute) {
    if (!isCacheable(query)) {
      return compute.apply(query);
    }
    long before = evictionRuns.get();
    List<MetricStatistic> result = cache.get(query, compute);
    if (evictionRuns.get() != before) {
      cache.invalidate(query);
    }
    return result;
  }

  private boolean isCacheable(MetricQuery query) {
    return query.range().to().isBefore(cacheableBefore());
  }

  /**
   * Ranges ending before this may be cached, so only readings before it can change a cached result.
   * {@link #evict} ignores readings at or after it: change both together.
   */
  private Instant cacheableBefore() {
    return clock.instant().minus(properties.lateness());
  }

  /**
   * Evicts the entries the stored readings could change. In a transaction, waits until it commits,
   * so a query that starts after the eviction sees the readings. A query already running when it
   * happens doesn't keep its result: see {@link #get}.
   */
  public void evictAfterCommit(Collection<MetricReading> readings) {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(
          new TransactionSynchronization() {
            @Override
            public void afterCommit() {
              evict(readings);
            }
          });
    } else {
      evict(readings);
    }
  }

  /**
   * Evicts the entries covering one of the late readings' sensors (or every sensor) at one of their
   * times. On-time readings are ignored: no cached range, nor one being computed, can contain them.
   * Late readings are summarised per sensor first, so a bulk insert costs one pass over the cache.
   */
  void evict(Collection<MetricReading> readings) {
    Instant cutoff = cacheableBefore();
    List<MetricReading> late =
        readings.stream().filter(reading -> reading.recordedAt().isBefore(cutoff)).toList();
    if (late.isEmpty()) {
      return;
    }
    // Before the shortcut below and the removal: an entry still being computed isn't in the cache
    // yet, and its query must see this cleanup when it finishes.
    evictionRuns.incrementAndGet();
    if (cache.estimatedSize() == 0) {
      return;
    }
    Map<SensorId, Span> spans =
        late.stream()
            .collect(
                Collectors.toMap(
                    MetricReading::sensorId,
                    reading -> new Span(reading.recordedAt(), reading.recordedAt()),
                    Span::merge));
    cache
        .asMap()
        .keySet()
        .removeIf(query ->
            spans.entrySet().stream()
                .anyMatch(sensor ->
                    (query.allSensors() || query.sensorIds().contains(sensor.getKey()))
                        && sensor.getValue().overlaps(query.range())));
  }

  /** Empties the cache. For tests that share a Spring context. */
  void clear() {
    cache.invalidateAll();
  }

  /** The earliest and latest time of one sensor's readings. */
  private record Span(Instant earliest, Instant latest) {

    Span merge(Span other) {
      return new Span(
          earliest.isBefore(other.earliest) ? earliest : other.earliest,
          latest.isAfter(other.latest) ? latest : other.latest);
    }

    /** Whether a reading in this span could fall in the range: from inclusive, to exclusive. */
    boolean overlaps(DateRange range) {
      return earliest.isBefore(range.to()) && !latest.isBefore(range.from());
    }
  }
}
