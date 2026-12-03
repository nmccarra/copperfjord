package com.niallmccarra.copperfjord.persistence.reading;

import com.niallmccarra.copperfjord.model.reading.MetricReading;
import com.niallmccarra.copperfjord.persistence.statistic.MetricStatisticsCache;
import com.niallmccarra.copperfjord.repository.ReadingRepository;
import java.util.List;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * The {@link ReadingRepository} the application uses: stores readings with the JDBC implementation,
 * then evicts the cached statistics they change. Every way readings arrive goes through here, so
 * none can leave a stale entry behind.
 */
@Component
@Primary
class EvictingReadingRepository implements ReadingRepository {

  private final JdbcReadingRepository delegate;
  private final MetricStatisticsCache cache;

  EvictingReadingRepository(JdbcReadingRepository delegate, MetricStatisticsCache cache) {
    this.delegate = delegate;
    this.cache = cache;
  }

  @Override
  public int addAll(List<MetricReading> readings) {
    int inserted = delegate.addAll(readings);
    cache.evictAfterCommit(readings);
    return inserted;
  }
}
