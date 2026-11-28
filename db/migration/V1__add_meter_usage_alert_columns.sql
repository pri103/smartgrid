-- Additive migration for an existing smartgrid database.
-- Live column names are unchanged: meter_number, owner, consumption, threshold.
-- Hibernate ddl-auto=update also adds these columns. This script backfills
-- rows that already exist and adds foreign keys only when the data is clean.

ALTER TABLE meters ADD COLUMN IF NOT EXISTS installed_date date;
UPDATE meters SET installed_date = CURRENT_DATE WHERE installed_date IS NULL;

ALTER TABLE usage_records ADD COLUMN IF NOT EXISTS voltage double precision;
UPDATE usage_records SET voltage = 230.0 WHERE voltage IS NULL;

ALTER TABLE alerts ADD COLUMN IF NOT EXISTS usage_id bigint;
ALTER TABLE alerts ADD COLUMN IF NOT EXISTS alert_type varchar(32);
ALTER TABLE alerts ADD COLUMN IF NOT EXISTS severity varchar(16);
UPDATE alerts SET alert_type = 'OVERLOAD' WHERE alert_type IS NULL;
UPDATE alerts SET severity = 'HIGH' WHERE severity IS NULL;

-- usage_records.meter_id -> meters.meter_id
-- Skipped when any usage row points at a meter that is not in meters.
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_usage_records_meter'
    ) AND NOT EXISTS (
        SELECT 1
        FROM usage_records u
        LEFT JOIN meters m ON m.meter_id = u.meter_id
        WHERE m.meter_id IS NULL
    ) THEN
        ALTER TABLE usage_records
            ADD CONSTRAINT fk_usage_records_meter
            FOREIGN KEY (meter_id) REFERENCES meters (meter_id);
    END IF;
END $$;

-- alerts.usage_id -> usage_records.id
-- Null usage_id stays allowed. Meter-service readings do not have a usage row.
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_alerts_usage'
    ) AND NOT EXISTS (
        SELECT 1
        FROM alerts a
        LEFT JOIN usage_records u ON u.id = a.usage_id
        WHERE a.usage_id IS NOT NULL AND u.id IS NULL
    ) THEN
        ALTER TABLE alerts
            ADD CONSTRAINT fk_alerts_usage
            FOREIGN KEY (usage_id) REFERENCES usage_records (id);
    END IF;
END $$;
