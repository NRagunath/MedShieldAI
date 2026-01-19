package com.medshield.security;

import com.medshield.model.ConsentRecord;
import com.medshield.repository.AuditLogRepository;
import com.medshield.repository.ConsentRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ComplianceService {

    private final ConsentRecordRepository consentRecordRepository;
    private final AuditLogRepository auditLogRepository;
    private final EncryptionService encryptionService;

    /**
     * Check if user has active consent for a specific type
     */
    public boolean hasActiveConsent(UUID userId, String consentType) {
        return consentRecordRepository.findActiveConsent(userId, consentType, LocalDateTime.now())
                .isPresent();
    }

    /**
     * Grant consent
     */
    @Transactional
    public ConsentRecord grantConsent(UUID userId, String consentType, Map<String, Object> details,
            String ipAddress, LocalDateTime expiresAt) {
        ConsentRecord consent = ConsentRecord.builder()
                .userId(userId)
                .consentType(consentType)
                .granted(true)
                .consentDetails(details)
                .ipAddress(ipAddress)
                .expiresAt(expiresAt)
                .build();

        return consentRecordRepository.save(consent);
    }

    /**
     * Revoke consent
     */
    @Transactional
    public void revokeConsent(UUID consentId, String reason) {
        ConsentRecord consent = consentRecordRepository.findById(consentId)
                .orElseThrow(() -> new RuntimeException("Consent record not found"));

        consent.setRevokedAt(LocalDateTime.now());
        consent.setRevocationReason(reason);
        consentRecordRepository.save(consent);
    }

    /**
     * Anonymize personal data for reporting/analytics
     */
    public Map<String, Object> anonymizePatientData(Map<String, Object> patientData) {
        Map<String, Object> anonymized = new HashMap<>(patientData);

        // Remove or hash PII fields
        String[] piiFields = { "email", "phoneNumber", "fullName", "address", "ssn", "nationalId" };

        for (String field : piiFields) {
            if (anonymized.containsKey(field)) {
                Object value = anonymized.get(field);
                if (value != null) {
                    // Replace with hashed value
                    anonymized.put(field, hashValue(value.toString()));
                }
            }
        }

        return anonymized;
    }

    /**
     * Generate compliance report for data access
     */
    public Map<String, Object> generateDataAccessReport(UUID userId, LocalDateTime startDate, LocalDateTime endDate) {
        var auditLogs = auditLogRepository.findByTimestampBetween(startDate, endDate,
                org.springframework.data.domain.Pageable.unpaged());

        Map<String, Object> report = new HashMap<>();
        report.put("userId", userId);
        report.put("reportPeriod", Map.of("start", startDate, "end", endDate));
        report.put("totalAccesses", auditLogs.getTotalElements());
        report.put("accessLogs", auditLogs.getContent());

        return report;
    }

    /**
     * Export user data for GDPR compliance
     */
    public Map<String, Object> exportUserData(UUID userId) {
        // This would collect all user data from various tables
        Map<String, Object> userData = new HashMap<>();
        userData.put("userId", userId);
        userData.put("exportDate", LocalDateTime.now());
        userData.put("note", "Complete user data export for GDPR compliance");

        // In a real implementation, this would gather data from:
        // - User profile
        // - Medical records
        // - Appointments
        // - Consent records
        // - Audit logs

        return userData;
    }

    /**
     * Delete user data (right to be forgotten - GDPR)
     */
    @Transactional
    public void deleteUserData(UUID userId, String reason) {
        log.warn("Initiating user data deletion for userId: {}, reason: {}", userId, reason);

        // This would delete or anonymize data across all tables
        // In production, this should be carefully implemented with:
        // 1. Legal retention requirements check
        // 2. Cascade deletion or anonymization
        // 3. Audit trail of deletion
        // 4. Backup before deletion

        // For now, just log the request
        log.info("User data deletion request logged for userId: {}", userId);
    }

    /**
     * Check data retention policy and flag expired data
     */
    public void enforceDataRetentionPolicy() {
        // HIPAA requires minimum 6 years retention for medical records
        LocalDateTime retentionCutoff = LocalDateTime.now().minusYears(6);

        log.info("Checking data retention policy with cutoff date: {}", retentionCutoff);

        // In production, this would:
        // 1. Identify records older than retention period
        // 2. Archive or delete based on policy
        // 3. Maintain audit trail of retention actions
    }

    /**
     * Simple hash function for anonymization
     */
    private String hashValue(String value) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1)
                    hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString().substring(0, 16); // Return first 16 chars
        } catch (Exception e) {
            log.error("Failed to hash value", e);
            return "***ANONYMIZED***";
        }
    }

    /**
     * Log potential data breach
     */
    public void logDataBreach(String description, String severity, Map<String, Object> details) {
        log.error("POTENTIAL DATA BREACH: {} - Severity: {}", description, severity);

        // In production, this would:
        // 1. Create incident record
        // 2. Notify security team
        // 3. Trigger breach notification workflow
        // 4. Comply with 72-hour GDPR notification requirement
    }
}
