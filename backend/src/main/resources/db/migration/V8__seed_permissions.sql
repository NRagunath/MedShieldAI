-- Seed Permissions and Role-Permission Mappings
-- Defines default permissions for the healthcare system

-- Insert permissions for patient records
INSERT INTO permissions (name, resource_type, action, description) VALUES
    ('READ_PATIENT_RECORD', 'PATIENT_RECORD', 'READ', 'View patient medical records'),
    ('WRITE_PATIENT_RECORD', 'PATIENT_RECORD', 'WRITE', 'Create or update patient medical records'),
    ('DELETE_PATIENT_RECORD', 'PATIENT_RECORD', 'DELETE', 'Delete patient medical records'),
    
    -- Appointment permissions
    ('READ_APPOINTMENT', 'APPOINTMENT', 'READ', 'View appointments'),
    ('WRITE_APPOINTMENT', 'APPOINTMENT', 'WRITE', 'Create or update appointments'),
    ('DELETE_APPOINTMENT', 'APPOINTMENT', 'DELETE', 'Cancel appointments'),
    ('APPROVE_APPOINTMENT', 'APPOINTMENT', 'APPROVE', 'Approve appointment requests'),
    
    -- Prescription permissions
    ('READ_PRESCRIPTION', 'PRESCRIPTION', 'READ', 'View prescriptions'),
    ('WRITE_PRESCRIPTION', 'PRESCRIPTION', 'WRITE', 'Create or update prescriptions'),
    ('DELETE_PRESCRIPTION', 'PRESCRIPTION', 'DELETE', 'Delete prescriptions'),
    ('APPROVE_PRESCRIPTION', 'PRESCRIPTION', 'APPROVE', 'Approve prescriptions'),
    
    -- Emergency case permissions
    ('READ_EMERGENCY_CASE', 'EMERGENCY_CASE', 'READ', 'View emergency cases'),
    ('WRITE_EMERGENCY_CASE', 'EMERGENCY_CASE', 'WRITE', 'Create or update emergency cases'),
    ('RESPOND_EMERGENCY_CASE', 'EMERGENCY_CASE', 'RESPOND', 'Respond to emergency cases'),
    
    -- User management permissions
    ('READ_USER', 'USER', 'READ', 'View user profiles'),
    ('WRITE_USER', 'USER', 'WRITE', 'Create or update user profiles'),
    ('DELETE_USER', 'USER', 'DELETE', 'Delete user accounts'),
    
    -- Medical resource permissions
    ('READ_MEDICAL_RESOURCE', 'MEDICAL_RESOURCE', 'READ', 'View medical resources'),
    ('WRITE_MEDICAL_RESOURCE', 'MEDICAL_RESOURCE', 'WRITE', 'Create or update medical resources'),
    ('DELETE_MEDICAL_RESOURCE', 'MEDICAL_RESOURCE', 'DELETE', 'Delete medical resources'),
    
    -- Audit log permissions
    ('READ_AUDIT_LOG', 'AUDIT_LOG', 'READ', 'View audit logs'),
    
    -- Consent permissions
    ('READ_CONSENT', 'CONSENT', 'READ', 'View consent records'),
    ('WRITE_CONSENT', 'CONSENT', 'WRITE', 'Create or update consent records')
ON CONFLICT (name) DO NOTHING;

-- Assign permissions to PATIENT role
INSERT INTO role_permissions (role, permission_id)
SELECT 'PATIENT', id FROM permissions WHERE name IN (
    'READ_PATIENT_RECORD',  -- Can read own records
    'READ_APPOINTMENT',     -- Can view own appointments
    'WRITE_APPOINTMENT',    -- Can create appointments
    'READ_PRESCRIPTION',    -- Can view own prescriptions
    'READ_EMERGENCY_CASE',  -- Can view own emergency cases
    'WRITE_EMERGENCY_CASE', -- Can create emergency cases
    'READ_MEDICAL_RESOURCE', -- Can search for medical resources
    'READ_CONSENT',         -- Can view own consent records
    'WRITE_CONSENT'         -- Can grant/revoke consent
)
ON CONFLICT (role, permission_id) DO NOTHING;

-- Assign permissions to DOCTOR role
INSERT INTO role_permissions (role, permission_id)
SELECT 'DOCTOR', id FROM permissions WHERE name IN (
    'READ_PATIENT_RECORD',
    'WRITE_PATIENT_RECORD',
    'READ_APPOINTMENT',
    'WRITE_APPOINTMENT',
    'APPROVE_APPOINTMENT',
    'READ_PRESCRIPTION',
    'WRITE_PRESCRIPTION',
    'APPROVE_PRESCRIPTION',
    'READ_EMERGENCY_CASE',
    'WRITE_EMERGENCY_CASE',
    'RESPOND_EMERGENCY_CASE',
    'READ_MEDICAL_RESOURCE',
    'READ_CONSENT'
)
ON CONFLICT (role, permission_id) DO NOTHING;

-- Assign permissions to NURSE role
INSERT INTO role_permissions (role, permission_id)
SELECT 'NURSE', id FROM permissions WHERE name IN (
    'READ_PATIENT_RECORD',
    'WRITE_PATIENT_RECORD',
    'READ_APPOINTMENT',
    'WRITE_APPOINTMENT',
    'READ_PRESCRIPTION',
    'READ_EMERGENCY_CASE',
    'WRITE_EMERGENCY_CASE',
    'RESPOND_EMERGENCY_CASE',
    'READ_MEDICAL_RESOURCE'
)
ON CONFLICT (role, permission_id) DO NOTHING;

-- Assign permissions to PARAMEDIC role
INSERT INTO role_permissions (role, permission_id)
SELECT 'PARAMEDIC', id FROM permissions WHERE name IN (
    'READ_PATIENT_RECORD',
    'WRITE_PATIENT_RECORD',
    'READ_EMERGENCY_CASE',
    'WRITE_EMERGENCY_CASE',
    'RESPOND_EMERGENCY_CASE',
    'READ_MEDICAL_RESOURCE'
)
ON CONFLICT (role, permission_id) DO NOTHING;

-- Assign permissions to HEALTH_WORKER role
INSERT INTO role_permissions (role, permission_id)
SELECT 'HEALTH_WORKER', id FROM permissions WHERE name IN (
    'READ_PATIENT_RECORD',
    'READ_APPOINTMENT',
    'WRITE_APPOINTMENT',
    'READ_EMERGENCY_CASE',
    'WRITE_EMERGENCY_CASE',
    'READ_MEDICAL_RESOURCE'
)
ON CONFLICT (role, permission_id) DO NOTHING;

-- Assign all permissions to ADMIN role
INSERT INTO role_permissions (role, permission_id)
SELECT 'ADMIN', id FROM permissions
ON CONFLICT (role, permission_id) DO NOTHING;

-- Assign all permissions to SYSTEM_ADMIN role
INSERT INTO role_permissions (role, permission_id)
SELECT 'SYSTEM_ADMIN', id FROM permissions
ON CONFLICT (role, permission_id) DO NOTHING;
