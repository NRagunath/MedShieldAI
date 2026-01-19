package com.medshield.security;

import com.medshield.model.AuditLog;
import com.medshield.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Log an audit event asynchronously
     */
    @Async
    public void logAuditEvent(
            String action,
            String resourceType,
            UUID resourceId,
            Map<String, Object> requestData,
            Map<String, Object> responseData,
            boolean success,
            String errorMessage,
            String severity) {

        try {
            UUID userId = getCurrentUserId();
            String ipAddress = getClientIpAddress();
            String userAgent = getUserAgent();

            AuditLog auditLog = AuditLog.builder()
                    .userId(userId)
                    .action(action)
                    .resourceType(resourceType)
                    .resourceId(resourceId)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .requestData(sanitizeData(requestData))
                    .responseData(sanitizeData(responseData))
                    .success(success)
                    .errorMessage(errorMessage)
                    .severity(severity)
                    .timestamp(LocalDateTime.now())
                    .build();

            auditLogRepository.save(auditLog);
        } catch (Exception e) {
            log.error("Failed to log audit event", e);
        }
    }

    /**
     * Log successful data access
     */
    public void logDataAccess(String resourceType, UUID resourceId) {
        logAuditEvent("READ", resourceType, resourceId, null, null, true, null, "INFO");
    }

    /**
     * Log data modification
     */
    public void logDataModification(String action, String resourceType, UUID resourceId, Map<String, Object> changes) {
        logAuditEvent(action, resourceType, resourceId, changes, null, true, null, "INFO");
    }

    /**
     * Log authentication event
     */
    public void logAuthEvent(String action, String email, boolean success, String errorMessage) {
        Map<String, Object> requestData = Map.of("email", email);
        logAuditEvent(action, "AUTHENTICATION", null, requestData, null, success, errorMessage,
                success ? "INFO" : "WARNING");
    }

    /**
     * Log authorization failure
     */
    public void logAuthorizationFailure(String action, String resourceType, UUID resourceId) {
        logAuditEvent(action, resourceType, resourceId, null, null, false,
                "Access denied", "WARNING");
    }

    /**
     * Log security event (e.g., account lockout, suspicious activity)
     */
    public void logSecurityEvent(String action, String description, String severity) {
        Map<String, Object> data = Map.of("description", description);
        logAuditEvent(action, "SECURITY", null, data, null, true, null, severity);
    }

    /**
     * Get current authenticated user ID
     */
    private UUID getCurrentUserId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated() &&
                    !"anonymousUser".equals(authentication.getPrincipal())) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof com.medshield.model.User) {
                    return ((com.medshield.model.User) principal).getId();
                }
            }
        } catch (Exception e) {
            log.debug("Could not get current user ID", e);
        }
        return null;
    }

    /**
     * Get client IP address from request
     */
    private String getClientIpAddress() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder
                    .getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String xForwardedFor = request.getHeader("X-Forwarded-For");
                if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
                    return xForwardedFor.split(",")[0].trim();
                }
                return request.getRemoteAddr();
            }
        } catch (Exception e) {
            log.debug("Could not get client IP address", e);
        }
        return "unknown";
    }

    /**
     * Get user agent from request
     */
    private String getUserAgent() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder
                    .getRequestAttributes();
            if (attributes != null) {
                return attributes.getRequest().getHeader("User-Agent");
            }
        } catch (Exception e) {
            log.debug("Could not get user agent", e);
        }
        return "unknown";
    }

    /**
     * Sanitize sensitive data before logging (remove passwords, tokens, etc.)
     */
    private Map<String, Object> sanitizeData(Map<String, Object> data) {
        if (data == null) {
            return null;
        }

        // Remove sensitive fields
        String[] sensitiveFields = { "password", "passwordHash", "token", "refreshToken",
                "accessToken", "secret", "apiKey" };

        Map<String, Object> sanitized = new java.util.HashMap<>(data);
        for (String field : sensitiveFields) {
            if (sanitized.containsKey(field)) {
                sanitized.put(field, "***REDACTED***");
            }
        }

        return sanitized;
    }
}
