-- Enable PostGIS extension
CREATE EXTENSION IF NOT EXISTS postgis;

-- Create users table
CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL CHECK (role IN ('PATIENT', 'DOCTOR', 'ADMIN')),
    full_name VARCHAR(255) NOT NULL,
    phone_number VARCHAR(20),
    medical_info JSONB DEFAULT '{}',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for users
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);

-- Create medical_resources table
CREATE TABLE IF NOT EXISTS medical_resources (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL CHECK (type IN ('HOSPITAL', 'CLINIC', 'PHARMACY', 'AMBULANCE')),
    location GEOGRAPHY(POINT, 4326) NOT NULL,
    address TEXT NOT NULL,
    phone VARCHAR(20),
    services JSONB DEFAULT '[]',
    operating_hours JSONB DEFAULT '{}',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create geospatial index for medical_resources
CREATE INDEX IF NOT EXISTS idx_medical_resources_location ON medical_resources USING GIST(location);
CREATE INDEX IF NOT EXISTS idx_medical_resources_type ON medical_resources(type);

-- Insert sample admin user (password: admin123)
INSERT INTO users (email, password_hash, role, full_name, phone_number)
VALUES ('admin@medshield.com', '$2a$10$xqKhzJ5qZ5qZ5qZ5qZ5qZOqZ5qZ5qZ5qZ5qZ5qZ5qZ5qZ5qZ5qZ5q', 'ADMIN', 'Admin User', '+1234567890')
ON CONFLICT (email) DO NOTHING;

-- Insert sample medical resources
INSERT INTO medical_resources (name, type, location, address, phone, services, operating_hours)
VALUES 
    ('City General Hospital', 'HOSPITAL', ST_GeogFromText('POINT(77.2090 28.6139)'), '123 Main St, Delhi', '+91-11-12345678', 
     '["Emergency Care", "Surgery", "Cardiology", "Pediatrics", "ICU"]'::jsonb,
     '{"monday": {"open": "00:00", "close": "23:59"}, "tuesday": {"open": "00:00", "close": "23:59"}}'::jsonb),
    ('Community Health Clinic', 'CLINIC', ST_GeogFromText('POINT(77.2100 28.6150)'), '456 Park Ave, Delhi', '+91-11-87654321',
     '["General Medicine", "Vaccination", "Basic Diagnostics"]'::jsonb,
     '{"monday": {"open": "08:00", "close": "20:00"}, "tuesday": {"open": "08:00", "close": "20:00"}}'::jsonb),
    ('MedPlus Pharmacy', 'PHARMACY', ST_GeogFromText('POINT(77.2080 28.6130)'), '789 Health Rd, Delhi', '+91-11-11223344',
     '["Prescription Medicines", "OTC Drugs", "Medical Supplies"]'::jsonb,
     '{"monday": {"open": "07:00", "close": "22:00"}, "tuesday": {"open": "07:00", "close": "22:00"}}'::jsonb)
ON CONFLICT DO NOTHING;
