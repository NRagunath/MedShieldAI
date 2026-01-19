-- V9: AI Enhancements
-- Add tables for medical kits, AI cache, and triage assessments

-- Medical Kits Table
CREATE TABLE medical_kits (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    items JSONB NOT NULL,
    completeness_score INTEGER,
    location_type VARCHAR(50),
    family_size INTEGER,
    special_conditions JSONB,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_medical_kit_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE INDEX idx_medical_kits_user_id ON medical_kits(user_id);

-- AI Cache Entries Table
CREATE TABLE ai_cache_entries (
    id BIGSERIAL PRIMARY KEY,
    cache_key VARCHAR(255) UNIQUE NOT NULL,
    cached_response JSONB NOT NULL,
    emergency_type VARCHAR(100),
    language VARCHAR(10),
    hit_count BIGINT DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_accessed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_ai_cache_key ON ai_cache_entries(cache_key);
CREATE INDEX idx_ai_cache_emergency_type ON ai_cache_entries(emergency_type);
CREATE INDEX idx_ai_cache_language ON ai_cache_entries(language);

-- Triage Assessments Table
CREATE TABLE triage_assessments (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT,
    symptoms JSONB NOT NULL,
    vital_signs JSONB,
    chief_complaint TEXT,
    rule_based_score INTEGER,
    ai_score INTEGER,
    combined_urgency_score INTEGER,
    urgency_level VARCHAR(50),
    ai_reasoning TEXT,
    recommended_action TEXT,
    recommended_specialty VARCHAR(100),
    possible_conditions JSONB,
    confidence_score DOUBLE PRECISION,
    requires_immediate_attention BOOLEAN,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_triage_assessment_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX idx_triage_assessments_user_id ON triage_assessments(user_id);
CREATE INDEX idx_triage_assessments_created_at ON triage_assessments(created_at);
CREATE INDEX idx_triage_assessments_urgency_score ON triage_assessments(combined_urgency_score);

-- Add comments for documentation
COMMENT ON TABLE medical_kits IS 'Stores user medical emergency kit information';
COMMENT ON TABLE ai_cache_entries IS 'Persistent cache for AI-generated emergency responses';
COMMENT ON TABLE triage_assessments IS 'Historical triage assessments with AI and rule-based scoring';
