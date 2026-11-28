-- Migration: Align meters primary key to meter_id and reconnect foreign keys
BEGIN;

-- 1. Drop dependent foreign keys temporarily
ALTER TABLE meter_readings DROP CONSTRAINT IF EXISTS fk_meter_readings_meter;
ALTER TABLE alerts DROP CONSTRAINT IF EXISTS fk_alerts_meter;

-- 2. Rename primary key column on meters: id -> meter_id
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'meters' AND column_name = 'id'
    ) AND NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'meters' AND column_name = 'meter_id'
    ) THEN
        ALTER TABLE meters RENAME COLUMN id TO meter_id;
    END IF;
END $$;

-- 3. Ensure FK on meters.user_id -> users(id)
ALTER TABLE meters DROP CONSTRAINT IF EXISTS fk_meters_user;
ALTER TABLE meters
    ADD CONSTRAINT fk_meters_user
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL;

-- 4. Reconnect meter_readings.meter_id -> meters(meter_id)
ALTER TABLE meter_readings
    ADD CONSTRAINT fk_meter_readings_meter
    FOREIGN KEY (meter_id) REFERENCES meters(meter_id) ON DELETE CASCADE;

-- 5. Reconnect alerts.meter_id -> meters(meter_id)
ALTER TABLE alerts
    ADD CONSTRAINT fk_alerts_meter
    FOREIGN KEY (meter_id) REFERENCES meters(meter_id) ON DELETE CASCADE;

COMMIT;
