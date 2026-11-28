-- 1. Add user_id column to meters
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_name = 'meters' AND column_name = 'user_id'
    ) THEN
        ALTER TABLE meters ADD COLUMN user_id BIGINT;
        ALTER TABLE meters ADD CONSTRAINT fk_meters_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL;
        CREATE INDEX idx_meters_user_id ON meters(user_id);
    END IF;

    -- 2. Add resolution_notes and resolved_at to alerts
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns 
        WHERE table_name = 'alerts' AND column_name = 'resolution_notes'
    ) THEN
        ALTER TABLE alerts ADD COLUMN resolution_notes VARCHAR(1000);
        ALTER TABLE alerts ADD COLUMN resolved_at TIMESTAMP;
    END IF;
END $$;

