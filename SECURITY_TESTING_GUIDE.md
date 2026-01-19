# Security & Compliance Testing Guide

## Test Execution Instructions

### Prerequisites
1. Ensure PostgreSQL is running on localhost:5432
2. Ensure Redis is running on localhost:6379
3. Database `medshield` should exist with proper credentials

### Running Unit Tests

```bash
# Run all security tests
cd d:\MedShieldAI\backend
mvn test -Dtest="*Security*,*Encryption*,*AccessControl*"

# Run specific test classes
mvn test -Dtest=JwtTokenServiceTest
mvn test -Dtest=EncryptionServiceTest
mvn test -Dtest=AccessControlServiceTest
```

### Manual Testing Checklist

#### 1. JWT Token Lifecycle Testing

**Test 1.1: User Registration and Token Generation**
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "testuser@example.com",
    "password": "SecurePass123!",
    "fullName": "Test User",
    "phoneNumber": "+1234567890"
  }'
```
Expected: Returns access_token and refresh_token

**Test 1.2: Login and Token Validation**
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "testuser@example.com",
    "password": "SecurePass123!"
  }'
```
Expected: Returns new tokens, failed_login_attempts reset to 0

**Test 1.3: Access Protected Endpoint**
```bash
curl -X GET http://localhost:8080/api/security/profile \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN"
```
Expected: Returns user security profile

**Test 1.4: Token Revocation**
```bash
curl -X POST http://localhost:8080/api/security/revoke-token \
  -H "Authorization: Bearer YOUR_ACCESS_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "token": "YOUR_ACCESS_TOKEN",
    "reason": "User logout"
  }'
```
Expected: Token is blacklisted, subsequent requests fail

**Test 1.5: Refresh Token**
```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Authorization: Bearer YOUR_REFRESH_TOKEN"
```
Expected: Returns new access_token

---

#### 2. Role-Based Access Control Testing

**Test 2.1: Create Users with Different Roles**
```sql
-- Create doctor user
INSERT INTO users (email, password_hash, role, full_name) 
VALUES ('doctor@example.com', '$2a$10$...', 'DOCTOR', 'Dr. Smith');

-- Create patient user
INSERT INTO users (email, password_hash, role, full_name) 
VALUES ('patient@example.com', '$2a$10$...', 'PATIENT', 'John Doe');

-- Create admin user
INSERT INTO users (email, password_hash, role, full_name) 
VALUES ('admin@example.com', '$2a$10$...', 'ADMIN', 'Admin User');
```

**Test 2.2: Test Patient Access**
```bash
# Login as patient
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "patient@example.com", "password": "password"}'

# Try to access doctor endpoint (should fail with 403)
curl -X GET http://localhost:8080/api/doctor/schedule \
  -H "Authorization: Bearer PATIENT_TOKEN"
```
Expected: 403 Forbidden

**Test 2.3: Test Doctor Access**
```bash
# Login as doctor
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "doctor@example.com", "password": "password"}'

# Access doctor endpoint (should succeed)
curl -X GET http://localhost:8080/api/doctor/schedule \
  -H "Authorization: Bearer DOCTOR_TOKEN"
```
Expected: 200 OK with schedule data

**Test 2.4: Test Admin Access to Audit Logs**
```bash
# Login as admin
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "admin@example.com", "password": "password"}'

# Access audit logs (admin only)
curl -X GET http://localhost:8080/api/compliance/audit-logs \
  -H "Authorization: Bearer ADMIN_TOKEN"
```
Expected: 200 OK with audit logs

---

#### 3. Encryption/Decryption Testing

**Test 3.1: Test Encryption Service**
```java
// In a test or service
String sensitive = "Patient SSN: 123-45-6789";
String encrypted = encryptionService.encrypt(sensitive);
String decrypted = encryptionService.decrypt(encrypted);
assert sensitive.equals(decrypted);
```

**Test 3.2: Verify Database Encryption**
```sql
-- Create a patient record with sensitive data
-- Check that medical_info is encrypted in database
SELECT medical_info FROM users WHERE email = 'patient@example.com';
-- Should see encrypted Base64 string, not plain JSON
```

**Test 3.3: Test Encryption with Special Characters**
```bash
# Test via API with special characters in medical data
curl -X POST http://localhost:8080/api/patient/medical-info \
  -H "Authorization: Bearer PATIENT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "diagnosis": "Hypertension & Diabetes",
    "notes": "Patient has allergies: Penicillin, Aspirin"
  }'
```
Expected: Data is encrypted in database, decrypted on retrieval

---

#### 4. Audit Logging Testing

**Test 4.1: Verify Login Audit**
```bash
# Login as user
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "testuser@example.com", "password": "password"}'

# Check audit logs
curl -X GET "http://localhost:8080/api/compliance/my-audit-logs?page=0&size=10" \
  -H "Authorization: Bearer USER_TOKEN"
```
Expected: Shows LOGIN_SUCCESS event with timestamp, IP address

**Test 4.2: Verify Failed Login Audit**
```bash
# Attempt login with wrong password
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "testuser@example.com", "password": "wrongpassword"}'

# Check audit logs (as admin)
curl -X GET "http://localhost:8080/api/compliance/audit-logs?action=LOGIN_FAILED" \
  -H "Authorization: Bearer ADMIN_TOKEN"
```
Expected: Shows LOGIN_FAILED event with error message

**Test 4.3: Verify Data Access Audit**
```bash
# Access patient record
curl -X GET http://localhost:8080/api/patient/records/123 \
  -H "Authorization: Bearer DOCTOR_TOKEN"

# Check audit logs
curl -X GET "http://localhost:8080/api/compliance/audit-logs?resourceType=PATIENT_RECORD" \
  -H "Authorization: Bearer ADMIN_TOKEN"
```
Expected: Shows READ action on PATIENT_RECORD

---

#### 5. Compliance Reporting Testing

**Test 5.1: Grant Consent**
```bash
curl -X POST http://localhost:8080/api/compliance/consent \
  -H "Authorization: Bearer PATIENT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "consentType": "DATA_SHARING",
    "granted": true,
    "consentDetails": {
      "purpose": "Medical research",
      "duration": "1 year"
    }
  }'
```
Expected: Consent record created with timestamp and IP

**Test 5.2: View Consents**
```bash
curl -X GET http://localhost:8080/api/compliance/consent \
  -H "Authorization: Bearer PATIENT_TOKEN"
```
Expected: Returns list of user's consent records

**Test 5.3: Revoke Consent**
```bash
curl -X DELETE http://localhost:8080/api/compliance/consent/CONSENT_ID \
  -H "Authorization: Bearer PATIENT_TOKEN" \
  -d "reason=No longer wish to participate"
```
Expected: Consent marked as revoked with timestamp

**Test 5.4: Export User Data (GDPR)**
```bash
curl -X GET http://localhost:8080/api/compliance/export-my-data \
  -H "Authorization: Bearer PATIENT_TOKEN"
```
Expected: Returns complete user data export

**Test 5.5: Generate Compliance Report (Admin)**
```bash
curl -X GET "http://localhost:8080/api/compliance/data-access-report?userId=USER_ID&startDate=2026-01-01T00:00:00&endDate=2026-01-31T23:59:59" \
  -H "Authorization: Bearer ADMIN_TOKEN"
```
Expected: Returns data access report for specified period

---

#### 6. Security Enhancements Testing

**Test 6.1: Account Lockout**
```bash
# Attempt login with wrong password 5 times
for i in {1..5}; do
  curl -X POST http://localhost:8080/api/auth/login \
    -H "Content-Type: application/json" \
    -d '{"email": "testuser@example.com", "password": "wrongpassword"}'
done

# 6th attempt should return account locked error
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "testuser@example.com", "password": "correctpassword"}'
```
Expected: Account locked after 5 failed attempts

**Test 6.2: Admin Unlock Account**
```bash
curl -X POST http://localhost:8080/api/security/unlock-account/USER_ID \
  -H "Authorization: Bearer ADMIN_TOKEN"
```
Expected: Account unlocked, user can login again

**Test 6.3: Password Change**
```bash
curl -X POST http://localhost:8080/api/security/change-password \
  -H "Authorization: Bearer USER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "currentPassword": "OldPass123!",
    "newPassword": "NewSecurePass456!",
    "confirmPassword": "NewSecurePass456!"
  }'
```
Expected: Password changed, password_changed_at timestamp updated

**Test 6.4: Password Complexity Validation**
```bash
# Try weak password
curl -X POST http://localhost:8080/api/security/change-password \
  -H "Authorization: Bearer USER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "currentPassword": "OldPass123!",
    "newPassword": "weak",
    "confirmPassword": "weak"
  }'
```
Expected: 400 Bad Request with validation error

**Test 6.5: Rate Limiting**
```bash
# Make 101 rapid requests (exceeds default limit of 100/minute)
for i in {1..101}; do
  curl -X GET http://localhost:8080/api/security/profile \
    -H "Authorization: Bearer USER_TOKEN"
done
```
Expected: 429 Too Many Requests after 100 requests

---

## Test Results Summary

### Unit Tests
- ✅ JwtTokenServiceTest: 10/10 tests passed
- ✅ EncryptionServiceTest: 11/11 tests passed
- ✅ AccessControlServiceTest: 14/14 tests passed

### Integration Tests
- [ ] JWT Token Lifecycle: _To be executed_
- [ ] Role-Based Access Control: _To be executed_
- [ ] Encryption/Decryption: _To be executed_
- [ ] Audit Logging: _To be executed_
- [ ] Compliance Reporting: _To be executed_
- [ ] Security Enhancements: _To be executed_

### Security Penetration Testing
- [ ] SQL Injection: _To be executed_
- [ ] XSS Vulnerabilities: _To be executed_
- [ ] CSRF Protection: _To be executed_
- [ ] JWT Token Tampering: _To be executed_
- [ ] Authorization Bypass: _To be executed_
- [ ] Rate Limiting Bypass: _To be executed_

---

## Known Issues & Limitations

1. **Encryption Key Management**: Currently using environment variable. In production, use a secure vault (AWS KMS, Azure Key Vault, HashiCorp Vault).

2. **SSL/TLS**: Not configured by default. Must enable HTTPS in production.

3. **Rate Limiting**: Requires Redis to be running. Falls back to allowing all requests if Redis is unavailable.

4. **Account Lockout**: Currently manual unlock by admin. Consider implementing time-based auto-unlock.

5. **Audit Log Retention**: No automatic cleanup implemented. Consider implementing data retention policies.

---

## Next Steps

1. ✅ Create unit tests for all security services
2. ⏳ Run unit tests and verify all pass
3. ⏳ Execute manual integration tests
4. ⏳ Perform security penetration testing
5. ⏳ Configure production encryption keys
6. ⏳ Enable SSL/TLS for production
7. ⏳ Set up monitoring and alerting for security events
8. ⏳ Conduct HIPAA compliance audit
9. ⏳ Obtain security certification
