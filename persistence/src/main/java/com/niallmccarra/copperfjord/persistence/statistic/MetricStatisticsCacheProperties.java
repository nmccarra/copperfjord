package com.niallmccarra.copperfjord.persistence.statistic;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings for the metric statistics cache, under {@code copperfjord.cache.metric-statistics}.
 *
 * @param lateness how late readings normally arrive. Only ranges that ended longer ago than this
 *     are cached, so on-time readings never change a cached result.
 * @param ttl how long an entry is kept at most, as a safety net behind eviction
 * @param maximumSize the most entries kept; the least recently used go first
 */
@ConfigurationProperties("copperfjord.cache.metric-statistics")
record MetricStatisticsCacheProperties(
    @DefaultValue("1h") Duration lateness,
    @DefaultValue("1h") Duration ttl,
    @DefaultValue("10000") long maximumSize) {}
