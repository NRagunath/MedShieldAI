-- Create file_metadata table
CREATE TABLE IF NOT EXISTS file_metadata (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_url VARCHAR(1000) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_type VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    size BIGINT NOT NULL,
    upload_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_file_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Create indexes for file_metadata
CREATE INDEX idx_file_user_id ON file_metadata(user_id);
CREATE INDEX idx_file_category ON file_metadata(category);
CREATE INDEX idx_file_upload_date ON file_metadata(upload_date);

-- Create video_sessions table
CREATE TABLE IF NOT EXISTS video_sessions (
    id BIGSERIAL PRIMARY KEY,
    appointment_id BIGINT NOT NULL,
    room_name VARCHAR(255) NOT NULL UNIQUE,
    start_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    end_time TIMESTAMP,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    participants TEXT,
    duration INTEGER,
    CONSTRAINT fk_video_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(id) ON DELETE CASCADE,
    CONSTRAINT chk_status CHECK (status IN ('SCHEDULED', 'ACTIVE', 'COMPLETED', 'CANCELLED'))
);

-- Create indexes for video_sessions
CREATE INDEX idx_video_appointment_id ON video_sessions(appointment_id);
CREATE INDEX idx_video_room_name ON video_sessions(room_name);
CREATE INDEX idx_video_status ON video_sessions(status);
CREATE INDEX idx_video_start_time ON video_sessions(start_time);

-- Add comments
COMMENT ON TABLE file_metadata IS 'Stores metadata for files uploaded to Firebase Storage';
COMMENT ON TABLE video_sessions IS 'Stores information about Jitsi video call sessions';

COMMENT ON COLUMN file_metadata.category IS 'File category: prescription, report, xray, general, etc.';
COMMENT ON COLUMN video_sessions.status IS 'Session status: SCHEDULED, ACTIVE, COMPLETED, CANCELLED';
COMMENT ON COLUMN video_sessions.duration IS 'Session duration in seconds';
