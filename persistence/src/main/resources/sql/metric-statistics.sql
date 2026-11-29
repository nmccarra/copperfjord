-- Statistics per sensor and metric over a date range, used by JdbcMetricStatisticsRepository.
--
-- One row per sensor and metric with at least one reading in [from, to): from inclusive, to
-- exclusive, so consecutive ranges never count a reading twice. Combinations with no readings are
-- left out. Every statistic is computed in the same pass over the rows; the caller picks the one
-- requested. Served by the index on (sensor_id, metric_type, recorded_at).
--
-- Parameters:
--   :from, :to     the date range (timestamptz)
--   :metrics       metric type names, for example 'TEMPERATURE'
--   :allSensors    true to include every sensor, ignoring :sensorIds
--   :sensorIds     the sensors to include when :allSensors is false (never empty)
SELECT sensor_id,
       metric_type,
       MIN(value) AS min,
       MAX(value) AS max,
       SUM(value) AS sum,
       AVG(value) AS avg,
       COUNT(*)   AS readings
FROM metric_reading
WHERE recorded_at >= :from
  AND recorded_at <  :to
  AND metric_type IN (:metrics)
  AND (:allSensors OR sensor_id IN (:sensorIds))
GROUP BY sensor_id, metric_type
ORDER BY sensor_id, metric_type
