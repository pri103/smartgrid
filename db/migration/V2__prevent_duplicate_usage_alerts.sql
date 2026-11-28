-- Prevent duplicate alerts for the same reading (usage_id) and anomaly type (alert_type).
-- Partial unique index keeps legacy rows with NULL usage_id unaffected.

BEGIN;

CREATE UNIQUE INDEX IF NOT EXISTS uq_alerts_usage_type
    ON alerts (usage_id, alert_type)
    WHERE usage_id IS NOT NULL;

COMMIT;
