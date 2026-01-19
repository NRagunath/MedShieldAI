-- V10: Sync Enhancements
-- Add tracking columns and sync support

-- Add deleted flag to SyncMetadata-related tables if strictly necessary,
-- but usually we track deletion via the sync_metadata table itself (operation = 'DELETE').
-- However, adding `last_synced_at` to user_devices or similar can be useful.

-- 1. Ensure sync_metadata has necessary columns (handled by Hibernate update or we do it here explicitly for safety)
DO $$ 
BEGIN 
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'sync_metadata' AND column_name = 'deleted') THEN
        ALTER TABLE sync_metadata ADD COLUMN deleted BOOLEAN DEFAULT FALSE;
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'sync_metadata' AND column_name = 'client_timestamp') THEN
        ALTER TABLE sync_metadata ADD COLUMN client_timestamp TIMESTAMP;
    END IF;
END $$;

-- 2. Create sync_queue table for server-side changes pushing to clients (Optional, usually we query entities by updated_at > last_sync)
-- But for explicit push notifications or efficient delta sync, a log table is useful.

CREATE TABLE IF NOT EXISTS sync_audit_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id UUID NOT NULL,
    operation VARCHAR(50) NOT NULL,
    change_timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sync_audit_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_sync_audit_user_time ON sync_audit_log(user_id, change_timestamp);

-- 3. Add versioning columns to main entities if they don't have them (Optimistic Locking)
-- Users
DO $$ 
BEGIN 
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'users' AND column_name = 'version') THEN
        ALTER TABLE users ADD COLUMN version BIGINT DEFAULT 0;
    END IF;
END $$;

-- Appointments
DO $$ 
BEGIN 
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'appointments' AND column_name = 'version') THEN
        ALTER TABLE appointments ADD COLUMN version BIGINT DEFAULT 0;
    END IF;
END $$;

-- Emergency Cases
DO $$ 
BEGIN 
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'emergency_cases' AND column_name = 'version') THEN
        ALTER TABLE emergency_cases ADD COLUMN version BIGINT DEFAULT 0;
    END IF;
END $$;

-- 4. Triggers to populate sync_audit_log automatically
CREATE OR REPLACE FUNCTION log_sync_audit()
RETURNS TRIGGER AS $$
DECLARE
    u_id UUID;
    op VARCHAR(50);
BEGIN
    op := TG_OP;
    
    -- Try to find user_id based on table
    IF (TG_TABLE_NAME = 'appointments') THEN
        u_id := NEW.patient_id; -- Default to patient, or maybe handle doctor logic separately
    ELSIF (TG_TABLE_NAME = 'emergency_cases') THEN
        u_id := NEW.user_id;
    ELSIF (TG_TABLE_NAME = 'users') THEN
        u_id := NEW.id;
    ELSE
        RETURN NULL; -- Skip if we can't determine owner
    END IF;

    INSERT INTO sync_audit_log (user_id, entity_type, entity_id, operation, change_timestamp)
    VALUES (u_id, TG_TABLE_NAME, NEW.id, op, CURRENT_TIMESTAMP);
    
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Apply triggers
DROP TRIGGER IF EXISTS trigger_audit_appointments ON appointments;
CREATE TRIGGER trigger_audit_appointments
    AFTER INSERT OR UPDATE ON appointments
    FOR EACH ROW
    EXECUTE FUNCTION log_sync_audit();

DROP TRIGGER IF EXISTS trigger_audit_emergency_cases ON emergency_cases;
CREATE TRIGGER trigger_audit_emergency_cases
    AFTER INSERT OR UPDATE ON emergency_cases
    FOR EACH ROW
    EXECUTE FUNCTION log_sync_audit();
