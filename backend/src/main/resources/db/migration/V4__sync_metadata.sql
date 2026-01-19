-- Create sync_metadata table
CREATE TABLE IF NOT EXISTS sync_metadata (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    device_id VARCHAR(255) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id UUID NOT NULL,
    entity_data JSONB NOT NULL,
    version BIGINT NOT NULL DEFAULT 1,
    operation VARCHAR(50) DEFAULT 'UPDATE' CHECK (operation IN ('CREATE', 'UPDATE', 'DELETE')),
    synced BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    synced_at TIMESTAMP
);

-- Create indexes for sync_metadata
CREATE INDEX IF NOT EXISTS idx_sync_metadata_user ON sync_metadata(user_id);
CREATE INDEX IF NOT EXISTS idx_sync_metadata_entity ON sync_metadata(entity_type, entity_id);
CREATE INDEX IF NOT EXISTS idx_sync_metadata_synced ON sync_metadata(synced);
CREATE INDEX IF NOT EXISTS idx_sync_metadata_updated ON sync_metadata(updated_at);

-- Enable scheduling for outbreak detection
CREATE EXTENSION IF NOT EXISTS pg_cron;
