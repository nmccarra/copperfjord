package com.niallmccarra.copperfjord.persistence;

import com.niallmccarra.copperfjord.model.MetricQuery;
import com.niallmccarra.copperfjord.model.MetricStatistic;
import com.niallmccarra.copperfjord.model.MetricType;
import com.niallmccarra.copperfjord.model.SensorId;
import com.niallmccarra.copperfjord.model.Statistic;
import com.niallmccarra.copperfjord.repository.MetricStatisticsRepository;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Computes statistics in Postgres with one {@code GROUP BY}, served by the index on {@code
 * (sensor_id, metric_type, recorded_at)}. Only one row per sensor and metric comes back, not every
 * reading.
 *
 * <p>The aggregate function comes from the {@link Statistic} enum, never from client input, and
 * every value is a bound parameter.
 */
@Component
class JdbcMetricStatisticsRepository implements MetricStatisticsRepository {

  private final NamedParameterJdbcTemplate jdbc;

  JdbcMetricStatisticsRepository(NamedParameterJdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public List<MetricStatistic> compute(MetricQuery query) {
    var sql =
        new StringBuilder()
            .append("SELECT sensor_id, metric_type, ")
            .append(aggregate(query.statistic()))
            .append(" AS value, COUNT(*) AS readings FROM metric_reading")
            .append(" WHERE recorded_at >= :from AND recorded_at < :to")
            .append(" AND metric_type IN (:metrics)");
    var params =
        new MapSqlParameterSource()
            .addValue("from", OffsetDateTime.ofInstant(query.range().from(), ZoneOffset.UTC))
            .addValue("to", OffsetDateTime.ofInstant(query.range().to(), ZoneOffset.UTC))
            .addValue("metrics", query.metrics().stream().map(MetricType::name).toList());
    if (!query.allSensors()) {
      sql.append(" AND sensor_id IN (:sensorIds)");
      params.addValue("sensorIds", query.sensorIds().stream().map(SensorId::value).toList());
    }
    sql.append(" GROUP BY sensor_id, metric_type ORDER BY sensor_id, metric_type");

    return jdbc.query(
        sql.toString(),
        params,
        (row, rowNumber) ->
            new MetricStatistic(
                new SensorId(row.getLong("sensor_id")),
                MetricType.valueOf(row.getString("metric_type")),
                row.getDouble("value"),
                row.getLong("readings")));
  }

  private static String aggregate(Statistic statistic) {
    return switch (statistic) {
      case MIN -> "MIN(value)";
      case MAX -> "MAX(value)";
      case SUM -> "SUM(value)";
      case AVG -> "AVG(value)";
    };
  }
}
