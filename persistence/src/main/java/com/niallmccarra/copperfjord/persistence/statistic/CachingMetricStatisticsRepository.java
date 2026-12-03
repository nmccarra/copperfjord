package com.niallmccarra.copperfjord.persistence.statistic;

import com.niallmccarra.copperfjord.model.statistic.MetricQuery;
import com.niallmccarra.copperfjord.model.statistic.MetricStatistic;
import com.niallmccarra.copperfjord.repository.MetricStatisticsRepository;
import java.util.List;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * The {@link MetricStatisticsRepository} the application uses: the SQL implementation behind a
 * cache. A decorator, so neither the use case nor the SQL knows about caching.
 */
@Component
@Primary
class CachingMetricStatisticsRepository implements MetricStatisticsRepository {

  private final JdbcMetricStatisticsRepository delegate;
  private final MetricStatisticsCache cache;

  CachingMetricStatisticsRepository(
      JdbcMetricStatisticsRepository delegate, MetricStatisticsCache cache) {
    this.delegate = delegate;
    this.cache = cache;
  }

  @Override
  public List<MetricStatistic> compute(MetricQuery query) {
    return cache.get(query, delegate::compute);
  }
}
