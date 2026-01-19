-- Create emergency_cases table
CREATE TABLE IF NOT EXISTS emergency_cases (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    medical_resource_id UUID REFERENCES medical_resources(id),
    emergency_type VARCHAR(100) NOT NULL,
    location GEOGRAPHY(POINT, 4326) NOT NULL,
    symptoms JSONB DEFAULT '[]',
    urgency_score INT CHECK (urgency_score >= 1 AND urgency_score <= 10),
    status VARCHAR(50) DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'RESOLVED', 'ESCALATED')),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP
);

-- Create indexes for emergency_cases
CREATE INDEX IF NOT EXISTS idx_emergency_cases_user ON emergency_cases(user_id);
CREATE INDEX IF NOT EXISTS idx_emergency_cases_status ON emergency_cases(status);
CREATE INDEX IF NOT EXISTS idx_emergency_cases_location ON emergency_cases USING GIST(location);
CREATE INDEX IF NOT EXISTS idx_emergency_cases_created ON emergency_cases(created_at DESC);
