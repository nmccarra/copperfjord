package com.niallmccarra.copperfjord.persistence.statistic;

import com.niallmccarra.copperfjord.model.metric.MetricType;
import com.niallmccarra.copperfjord.model.sensor.SensorId;
import com.niallmccarra.copperfjord.model.statistic.MetricQuery;
import com.niallmccarra.copperfjord.model.statistic.MetricStatistic;
import com.niallmccarra.copperfjord.model.statistic.Statistic;
import com.niallmccarra.copperfjord.repository.MetricStatisticsRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Computes statistics in Postgres with the fixed query in {@code sql/metric-statistics.sql}. Only
 * one row per sensor and metric comes back, not every reading, and no SQL is built at runtime.
 */
@Component
class JdbcMetricStatisticsRepository implements MetricStatisticsRepository {

  /**
   * Bound to {@code :sensorIds} when every sensor is wanted. {@code :allSensors} makes it
   * irrelevant, but SQL doesn't allow an empty {@code IN ()} list.
   */
  private static final List<Long> NO_SENSOR_FILTER = List.of(-1L);

  private final NamedParameterJdbcTemplate jdbc;
  private final String sql;

  JdbcMetricStatisticsRepository(
      NamedParameterJdbcTemplate jdbc,
      @Value("classpath:sql/metric-statistics.sql") Resource sqlFile)
      throws IOException {
    this.jdbc = jdbc;
    this.sql = sqlFile.getContentAsString(StandardCharsets.UTF_8);
  }

  @Override
  public List<MetricStatistic> compute(MetricQuery query) {
    var params =
        new MapSqlParameterSource()
            .addValue("from", OffsetDateTime.ofInstant(query.range().from(), ZoneOffset.UTC))
            .addValue("to", OffsetDateTime.ofInstant(query.range().to(), ZoneOffset.UTC))
            .addValue("metrics", query.metrics().stream().map(MetricType::name).toList())
            .addValue("allSensors", query.allSensors())
            .addValue(
                "sensorIds",
                query.allSensors()
                    ? NO_SENSOR_FILTER
                    : query.sensorIds().stream().map(SensorId::value).toList());
    var column = column(query.statistic());

    return jdbc.query(
        sql,
        params,
        (row, rowNumber) ->
            new MetricStatistic(
                new SensorId(row.getLong("sensor_id")),
                MetricType.valueOf(row.getString("metric_type")),
                row.getDouble(column),
                row.getLong("readings")));
  }

  /** The result column holding the requested statistic: {@code min}, {@code max} or {@code avg}. */
  private static String column(Statistic statistic) {
    return statistic.name().toLowerCase(Locale.ROOT);
  }
}
