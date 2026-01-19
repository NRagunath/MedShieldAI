package com.medshield.service;

import com.medshield.dto.AuthRequest;
import com.medshield.dto.AuthResponse;
import com.medshield.dto.RegisterRequest;
import com.medshield.model.User;
import com.medshield.model.UserRole;
import com.medshield.repository.UserRepository;
import com.medshield.security.AuditService;
import com.medshield.security.JwtTokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

        private final UserRepository userRepository;
        private final PasswordEncoder passwordEncoder;
        private final JwtTokenService jwtTokenService;
        private final AuthenticationManager authenticationManager;
        private final AuditService auditService;

        private static final int MAX_FAILED_ATTEMPTS = 5;
        private static final long LOCKOUT_DURATION_MINUTES = 30;

        @Transactional
        public AuthResponse register(RegisterRequest request) {
                // Check if user already exists
                if (userRepository.existsByEmail(request.getEmail())) {
                        throw new RuntimeException("Email already registered");
                }

                // Create new user
                User user = User.builder()
                                .email(request.getEmail())
                                .passwordHash(passwordEncoder.encode(request.getPassword()))
                                .fullName(request.getFullName())
                                .phoneNumber(request.getPhoneNumber())
                                .role(UserRole.PATIENT)
                                .medicalInfo(request.getMedicalInfo())
                                .build();

                userRepository.save(user);

                // Generate tokens
                String accessToken = jwtTokenService.generateToken(user);
                String refreshToken = jwtTokenService.generateRefreshToken(user);

                // Log registration
                auditService.logAuthEvent("REGISTER", user.getEmail(), true, null);

                return AuthResponse.builder()
                                .accessToken(accessToken)
                                .refreshToken(refreshToken)
                                .userId(user.getId())
                                .email(user.getEmail())
                                .role(user.getRole().name())
                                .build();
        }

        @Transactional
        public AuthResponse authenticate(AuthRequest request) {
                User user = userRepository.findByEmail(request.getEmail())
                                .orElseThrow(() -> new RuntimeException("User not found"));

                // Check if account is locked
                if (user.getAccountLocked()) {
                        auditService.logAuthEvent("LOGIN_FAILED", user.getEmail(), false, "Account is locked");
                        throw new RuntimeException("Account is locked. Please contact support.");
                }

                try {
                        authenticationManager.authenticate(
                                        new UsernamePasswordAuthenticationToken(
                                                        request.getEmail(),
                                                        request.getPassword()));

                        // Reset failed attempts on successful login
                        user.setFailedLoginAttempts(0);
                        user.setLastLoginAt(LocalDateTime.now());
                        userRepository.save(user);

                        String accessToken = jwtTokenService.generateToken(user);
                        String refreshToken = jwtTokenService.generateRefreshToken(user);

                        auditService.logAuthEvent("LOGIN_SUCCESS", user.getEmail(), true, null);

                        return AuthResponse.builder()
                                        .accessToken(accessToken)
                                        .refreshToken(refreshToken)
                                        .userId(user.getId())
                                        .email(user.getEmail())
                                        .role(user.getRole().name())
                                        .build();
                } catch (BadCredentialsException e) {
                        // Increment failed attempts
                        handleFailedLogin(user);
                        auditService.logAuthEvent("LOGIN_FAILED", user.getEmail(), false, "Invalid credentials");
                        throw new RuntimeException("Invalid email or password");
                }
        }

        public AuthResponse refreshToken(String refreshToken) {
                String token = refreshToken.startsWith("Bearer ") ? refreshToken.substring(7) : refreshToken;
                String userEmail = jwtTokenService.extractUsername(token);

                User user = userRepository.findByEmail(userEmail)
                                .orElseThrow(() -> new RuntimeException("User not found"));

                if (!jwtTokenService.isTokenValid(token, user)) {
                        auditService.logAuthEvent("TOKEN_REFRESH_FAILED", user.getEmail(), false,
                                        "Invalid refresh token");
                        throw new RuntimeException("Invalid refresh token");
                }

                String newAccessToken = jwtTokenService.generateToken(user);

                auditService.logAuthEvent("TOKEN_REFRESHED", user.getEmail(), true, null);

                return AuthResponse.builder()
                                .accessToken(newAccessToken)
                                .refreshToken(token)
                                .userId(user.getId())
                                .email(user.getEmail())
                                .role(user.getRole().name())
                                .build();
        }

        public User getCurrentUserProfile() {
                String email = SecurityContextHolder.getContext().getAuthentication().getName();
                return userRepository.findByEmail(email)
                                .orElseThrow(() -> new RuntimeException("User not found"));
        }

        /**
         * Handle failed login attempt and lock account if threshold exceeded
         */
        @Transactional
        private void handleFailedLogin(User user) {
                int attempts = user.getFailedLoginAttempts() + 1;
                user.setFailedLoginAttempts(attempts);

                if (attempts >= MAX_FAILED_ATTEMPTS) {
                        user.setAccountLocked(true);
                        user.setLockReason("Too many failed login attempts");
                        log.warn("Account locked for user {} after {} failed attempts", user.getEmail(), attempts);
                        auditService.logSecurityEvent("ACCOUNT_LOCKED",
                                        "Account locked for user: " + user.getEmail() + " after " + attempts
                                                        + " failed attempts",
                                        "WARNING");
                }

                userRepository.save(user);
        }
}
