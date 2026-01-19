package com.medshield.security;

import com.medshield.model.User;
import com.medshield.model.UserRole;
import com.medshield.repository.TokenBlacklistRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtTokenServiceTest {

    @Mock
    private TokenBlacklistRepository tokenBlacklistRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private JwtTokenService jwtTokenService;

    private User testUser;
    private final String TEST_SECRET = "dGVzdC1zZWNyZXQta2V5LWZvci1qd3QtdG9rZW4tdGVzdGluZy1wdXJwb3Nlcy1vbmx5LW1pbmltdW0tMzItY2hhcmFjdGVycw==";

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(UUID.randomUUID())
                .email("test@example.com")
                .fullName("Test User")
                .role(UserRole.PATIENT)
                .passwordHash("hashedPassword")
                .build();

        // Set private fields using reflection
        ReflectionTestUtils.setField(jwtTokenService, "secretKey", TEST_SECRET);
        ReflectionTestUtils.setField(jwtTokenService, "jwtExpiration", 86400000L); // 24 hours
        ReflectionTestUtils.setField(jwtTokenService, "refreshExpiration", 604800000L); // 7 days
    }

    @Test
    void testGenerateToken_Success() {
        // When
        String token = jwtTokenService.generateToken(testUser);

        // Then
        assertNotNull(token);
        assertTrue(token.length() > 0);
        verify(auditService, times(1)).logSecurityEvent(eq("TOKEN_GENERATED"), anyString(), eq("INFO"));
    }

    @Test
    void testGenerateRefreshToken_Success() {
        // When
        String refreshToken = jwtTokenService.generateRefreshToken(testUser);

        // Then
        assertNotNull(refreshToken);
        assertTrue(refreshToken.length() > 0);
        verify(auditService, times(1)).logSecurityEvent(eq("TOKEN_GENERATED"), anyString(), eq("INFO"));
    }

    @Test
    void testExtractUsername_Success() {
        // Given
        String token = jwtTokenService.generateToken(testUser);

        // When
        String username = jwtTokenService.extractUsername(token);

        // Then
        assertEquals(testUser.getEmail(), username);
    }

    @Test
    void testIsTokenValid_ValidToken_ReturnsTrue() {
        // Given
        String token = jwtTokenService.generateToken(testUser);
        when(tokenBlacklistRepository.existsByJti(anyString())).thenReturn(false);

        // When
        boolean isValid = jwtTokenService.isTokenValid(token, testUser);

        // Then
        assertTrue(isValid);
    }

    @Test
    void testIsTokenValid_BlacklistedToken_ReturnsFalse() {
        // Given
        String token = jwtTokenService.generateToken(testUser);
        when(tokenBlacklistRepository.existsByJti(anyString())).thenReturn(true);

        // When
        boolean isValid = jwtTokenService.isTokenValid(token, testUser);

        // Then
        assertFalse(isValid);
        verify(auditService, times(1)).logSecurityEvent(eq("BLACKLISTED_TOKEN_USE"), anyString(), eq("WARNING"));
    }

    @Test
    void testRevokeToken_Success() {
        // Given
        String token = jwtTokenService.generateToken(testUser);
        String reason = "User logout";
        String ipAddress = "192.168.1.1";

        // When
        jwtTokenService.revokeToken(token, reason, ipAddress);

        // Then
        verify(tokenBlacklistRepository, times(1)).save(any());
        verify(auditService, times(1)).logSecurityEvent(eq("TOKEN_REVOKED"), anyString(), eq("INFO"));
    }

    @Test
    void testRotateRefreshToken_Success() {
        // Given
        String oldRefreshToken = jwtTokenService.generateRefreshToken(testUser);
        String ipAddress = "192.168.1.1";

        // When
        String newRefreshToken = jwtTokenService.rotateRefreshToken(oldRefreshToken, testUser, ipAddress);

        // Then
        assertNotNull(newRefreshToken);
        assertNotEquals(oldRefreshToken, newRefreshToken);
        verify(tokenBlacklistRepository, times(1)).save(any()); // Old token blacklisted
    }

    @Test
    void testExtractJti_Success() {
        // Given
        String token = jwtTokenService.generateToken(testUser);

        // When
        String jti = jwtTokenService.extractJti(token);

        // Then
        assertNotNull(jti);
        assertTrue(jti.length() > 0);
    }

    @Test
    void testIsTokenBlacklisted_TokenBlacklisted_ReturnsTrue() {
        // Given
        String jti = UUID.randomUUID().toString();
        when(tokenBlacklistRepository.existsByJti(jti)).thenReturn(true);

        // When
        boolean isBlacklisted = jwtTokenService.isTokenBlacklisted(jti);

        // Then
        assertTrue(isBlacklisted);
    }

    @Test
    void testIsTokenBlacklisted_TokenNotBlacklisted_ReturnsFalse() {
        // Given
        String jti = UUID.randomUUID().toString();
        when(tokenBlacklistRepository.existsByJti(jti)).thenReturn(false);

        // When
        boolean isBlacklisted = jwtTokenService.isTokenBlacklisted(jti);

        // Then
        assertFalse(isBlacklisted);
    }
}
