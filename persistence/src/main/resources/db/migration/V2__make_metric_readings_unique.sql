-- Sensors retry on network errors, so the same reading can arrive more than once. Keep one row per
-- sensor, metric and moment: inserts use ON CONFLICT DO NOTHING, so the first value stored wins.

-- Remove duplicates stored before the constraint existed, keeping the first row of each.
DELETE FROM metric_reading later
USING metric_reading earlier
WHERE later.sensor_id = earlier.sensor_id
  AND later.metric_type = earlier.metric_type
  AND later.recorded_at = earlier.recorded_at
  AND later.id > earlier.id;

-- The constraint's unique index is on the same columns as the V1 index, so it serves every query
-- in its place, and writes keep maintaining one index rather than two.
DROP INDEX idx_metric_reading_sensor_metric_recorded;

ALTER TABLE metric_reading
    ADD CONSTRAINT uq_metric_reading_sensor_metric_recorded
    UNIQUE (sensor_id, metric_type, recorded_at);
