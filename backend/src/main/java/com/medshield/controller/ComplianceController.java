package com.medshield.controller;

import com.medshield.dto.AuditLogResponse;
import com.medshield.dto.ConsentRequest;
import com.medshield.model.AuditLog;
import com.medshield.model.ConsentRecord;
import com.medshield.model.User;
import com.medshield.repository.AuditLogRepository;
import com.medshield.repository.ConsentRecordRepository;
import com.medshield.security.ComplianceService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/compliance")
@RequiredArgsConstructor
public class ComplianceController {

    private final AuditLogRepository auditLogRepository;
    private final ConsentRecordRepository consentRecordRepository;
    private final ComplianceService complianceService;

    /**
     * Get audit logs (admin only)
     */
    @GetMapping("/audit-logs")
    public ResponseEntity<Page<AuditLogResponse>> getAuditLogs(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            Authentication authentication) {

        User user = (User) authentication.getPrincipal();
        if (!user.getRole().name().contains("ADMIN")) {
            return ResponseEntity.status(403).build();
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by("timestamp").descending());
        Page<AuditLog> auditLogs;

        if (userId != null) {
            auditLogs = auditLogRepository.findByUserId(userId, pageable);
        } else if (action != null) {
            auditLogs = auditLogRepository.findByAction(action, pageable);
        } else if (resourceType != null) {
            auditLogs = auditLogRepository.findByResourceType(resourceType, pageable);
        } else if (startDate != null && endDate != null) {
            auditLogs = auditLogRepository.findByTimestampBetween(startDate, endDate, pageable);
        } else {
            auditLogs = auditLogRepository.findAll(pageable);
        }

        Page<AuditLogResponse> response = auditLogs.map(this::mapToResponse);
        return ResponseEntity.ok(response);
    }

    /**
     * Get user's own audit logs
     */
    @GetMapping("/my-audit-logs")
    public ResponseEntity<Page<AuditLogResponse>> getMyAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            Authentication authentication) {

        User user = (User) authentication.getPrincipal();
        Pageable pageable = PageRequest.of(page, size, Sort.by("timestamp").descending());
        Page<AuditLog> auditLogs = auditLogRepository.findByUserId(user.getId(), pageable);
        Page<AuditLogResponse> response = auditLogs.map(this::mapToResponse);

        return ResponseEntity.ok(response);
    }

    /**
     * Grant consent
     */
    @PostMapping("/consent")
    public ResponseEntity<?> grantConsent(
            @Valid @RequestBody ConsentRequest request,
            HttpServletRequest httpRequest,
            Authentication authentication) {

        User user = (User) authentication.getPrincipal();
        String ipAddress = getClientIpAddress(httpRequest);

        ConsentRecord consent = complianceService.grantConsent(
                user.getId(),
                request.getConsentType(),
                request.getConsentDetails(),
                ipAddress,
                request.getExpiresAt());

        return ResponseEntity.ok(Map.of(
                "message", "Consent recorded successfully",
                "consentId", consent.getId(),
                "consentType", consent.getConsentType(),
                "granted", consent.getGranted(),
                "grantedAt", consent.getGrantedAt()));
    }

    /**
     * Get user's consent records
     */
    @GetMapping("/consent")
    public ResponseEntity<List<ConsentRecord>> getMyConsents(Authentication authentication) {
        User user = (User) authentication.getPrincipal();
        List<ConsentRecord> consents = consentRecordRepository.findByUserId(user.getId());
        return ResponseEntity.ok(consents);
    }

    /**
     * Revoke consent
     */
    @DeleteMapping("/consent/{consentId}")
    public ResponseEntity<?> revokeConsent(
            @PathVariable UUID consentId,
            @RequestParam(required = false) String reason,
            Authentication authentication) {

        User user = (User) authentication.getPrincipal();

        ConsentRecord consent = consentRecordRepository.findById(consentId)
                .orElseThrow(() -> new RuntimeException("Consent record not found"));

        // Verify ownership
        if (!consent.getUserId().equals(user.getId())) {
            return ResponseEntity.status(403).body(Map.of(
                    "error", "Access denied: You can only revoke your own consents"));
        }

        complianceService.revokeConsent(consentId, reason != null ? reason : "User revoked consent");

        return ResponseEntity.ok(Map.of(
                "message", "Consent revoked successfully",
                "consentId", consentId,
                "revokedAt", LocalDateTime.now()));
    }

    /**
     * Export user data (GDPR right to data portability)
     */
    @GetMapping("/export-my-data")
    public ResponseEntity<?> exportMyData(Authentication authentication) {
        User user = (User) authentication.getPrincipal();
        Map<String, Object> userData = complianceService.exportUserData(user.getId());
        return ResponseEntity.ok(userData);
    }

    /**
     * Generate data access report (admin only)
     */
    @GetMapping("/data-access-report")
    public ResponseEntity<?> generateDataAccessReport(
            @RequestParam UUID userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            Authentication authentication) {

        User admin = (User) authentication.getPrincipal();
        if (!admin.getRole().name().contains("ADMIN")) {
            return ResponseEntity.status(403).build();
        }

        Map<String, Object> report = complianceService.generateDataAccessReport(userId, startDate, endDate);
        return ResponseEntity.ok(report);
    }

    private AuditLogResponse mapToResponse(AuditLog auditLog) {
        return AuditLogResponse.builder()
                .id(auditLog.getId())
                .userId(auditLog.getUserId())
                .action(auditLog.getAction())
                .resourceType(auditLog.getResourceType())
                .resourceId(auditLog.getResourceId())
                .ipAddress(auditLog.getIpAddress())
                .userAgent(auditLog.getUserAgent())
                .requestData(auditLog.getRequestData())
                .responseData(auditLog.getResponseData())
                .success(auditLog.getSuccess())
                .errorMessage(auditLog.getErrorMessage())
                .timestamp(auditLog.getTimestamp())
                .severity(auditLog.getSeverity())
                .build();
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
