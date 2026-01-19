package com.medshield.controller;

import com.medshield.dto.PasswordChangeRequest;
import com.medshield.dto.TokenRevocationRequest;
import com.medshield.model.User;
import com.medshield.repository.UserRepository;
import com.medshield.security.AuditService;
import com.medshield.security.JwtTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/security")
@RequiredArgsConstructor
public class SecurityController {

    private final JwtTokenService jwtTokenService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    /**
     * Revoke a token (logout)
     */
    @PostMapping("/revoke-token")
    public ResponseEntity<?> revokeToken(
            @Valid @RequestBody TokenRevocationRequest request,
            HttpServletRequest httpRequest) {

        String ipAddress = getClientIpAddress(httpRequest);
        String reason = request.getReason() != null ? request.getReason() : "User logout";

        jwtTokenService.revokeToken(request.getToken(), reason, ipAddress);

        auditService.logSecurityEvent("TOKEN_REVOKED",
                "Token revoked by user, reason: " + reason, "INFO");

        return ResponseEntity.ok(Map.of(
                "message", "Token revoked successfully",
                "revokedAt", LocalDateTime.now()));
    }

    /**
     * Change password
     */
    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @Valid @RequestBody PasswordChangeRequest request,
            Authentication authentication) {

        // Validate passwords match
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "New password and confirmation do not match"));
        }

        User user = (User) authentication.getPrincipal();

        // Verify current password
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            auditService.logSecurityEvent("PASSWORD_CHANGE_FAILED",
                    "Invalid current password for user: " + user.getEmail(), "WARNING");
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Current password is incorrect"));
        }

        // Update password
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordChangedAt(LocalDateTime.now());
        userRepository.save(user);

        auditService.logSecurityEvent("PASSWORD_CHANGED",
                "Password changed for user: " + user.getEmail(), "INFO");

        return ResponseEntity.ok(Map.of(
                "message", "Password changed successfully",
                "changedAt", LocalDateTime.now()));
    }

    /**
     * Get current user's security info
     */
    @GetMapping("/profile")
    public ResponseEntity<?> getSecurityProfile(Authentication authentication) {
        User user = (User) authentication.getPrincipal();

        return ResponseEntity.ok(Map.of(
                "userId", user.getId(),
                "email", user.getEmail(),
                "role", user.getRole(),
                "accountLocked", user.getAccountLocked(),
                "twoFactorEnabled", user.getTwoFactorEnabled(),
                "lastLoginAt", user.getLastLoginAt(),
                "passwordChangedAt", user.getPasswordChangedAt(),
                "failedLoginAttempts", user.getFailedLoginAttempts()));
    }

    /**
     * Unlock account (admin only)
     */
    @PostMapping("/unlock-account/{userId}")
    public ResponseEntity<?> unlockAccount(
            @PathVariable String userId,
            Authentication authentication) {

        User admin = (User) authentication.getPrincipal();

        // Check if user is admin
        if (!admin.getRole().name().contains("ADMIN")) {
            return ResponseEntity.status(403).body(Map.of(
                    "error", "Access denied: Admin privileges required"));
        }

        User user = userRepository.findById(java.util.UUID.fromString(userId))
                .orElseThrow(() -> new RuntimeException("User not found"));

        user.setAccountLocked(false);
        user.setLockReason(null);
        user.setFailedLoginAttempts(0);
        userRepository.save(user);

        auditService.logSecurityEvent("ACCOUNT_UNLOCKED",
                "Account unlocked for user: " + user.getEmail() + " by admin: " + admin.getEmail(),
                "INFO");

        return ResponseEntity.ok(Map.of(
                "message", "Account unlocked successfully",
                "userId", user.getId()));
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
