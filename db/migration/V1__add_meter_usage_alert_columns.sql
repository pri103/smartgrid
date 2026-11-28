-- Idempotent additive migration for the existing smartgrid PostgreSQL database.
-- Preserves all existing records and column names (meter_number, owner, consumption, threshold).
-- Safe for independent microservices sharing one PostgreSQL database:
--   * usage_records.meter_id logically references meters.meter_id (validated via METER-SERVICE OpenFeign API).
--   * alerts.usage_id logically references usage_records.id (nullable for alerts raised outside usage ingestion).
--   * Hard cross-service foreign keys are intentionally NOT added on usage_records.meter_id or alerts.usage_id
--     so DELETE /meters/{id} and independent service evolution remain unblocked.

BEGIN;

-- 1. Meters: ensure installed_date exists and backfill NULL rows
ALTER TABLE meters ADD COLUMN IF NOT EXISTS installed_date date;
UPDATE meters SET installed_date = CURRENT_DATE WHERE installed_date IS NULL;

-- 2. Usage records: ensure voltage exists, backfill NULL rows, and add composite index
ALTER TABLE usage_records ADD COLUMN IF NOT EXISTS voltage double precision;
UPDATE usage_records SET voltage = 230.0 WHERE voltage IS NULL;
CREATE INDEX IF NOT EXISTS idx_usage_meter_time ON usage_records (meter_id, "timestamp" DESC);

-- 3. Sync historical meter_readings into canonical usage_records (no duplicates, preserves meter_readings)
INSERT INTO usage_records (meter_id, "timestamp", consumption, voltage)
SELECT mr.meter_id, mr."timestamp", mr.consumption, 230.0
FROM meter_readings mr
WHERE NOT EXISTS (
    SELECT 1
    FROM usage_records ur
    WHERE ur.meter_id = mr.meter_id
      AND ur."timestamp" = mr."timestamp"
      AND ur.consumption = mr.consumption
);

-- 4. Alerts: ensure usage_id, alert_type, severity exist, backfill NULL rows, and add indexes
ALTER TABLE alerts ADD COLUMN IF NOT EXISTS usage_id bigint;
ALTER TABLE alerts ADD COLUMN IF NOT EXISTS alert_type varchar(255);
ALTER TABLE alerts ADD COLUMN IF NOT EXISTS severity varchar(255);
UPDATE alerts SET alert_type = 'OVERLOAD' WHERE alert_type IS NULL;
UPDATE alerts SET severity = 'HIGH' WHERE severity IS NULL;

CREATE INDEX IF NOT EXISTS idx_alerts_usage_id ON alerts (usage_id);
CREATE INDEX IF NOT EXISTS idx_alerts_type ON alerts (alert_type);

COMMIT;
