package com.medshield.security;

import com.medshield.model.TokenBlacklist;
import com.medshield.model.User;
import com.medshield.repository.TokenBlacklistRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.Key;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
@Slf4j
public class JwtTokenService {

    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final AuditService auditService;

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    @Value("${jwt.refresh-expiration}")
    private long refreshExpiration;

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractJti(String token) {
        return extractClaim(token, Claims::getId);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    public String generateToken(UserDetails userDetails) {
        Map<String, Object> extraClaims = new HashMap<>();
        if (userDetails instanceof User) {
            User user = (User) userDetails;
            extraClaims.put("userId", user.getId().toString());
            extraClaims.put("role", user.getRole().name());
        }
        return generateToken(extraClaims, userDetails);
    }

    public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
        return buildToken(extraClaims, userDetails, jwtExpiration, "ACCESS");
    }

    public String generateRefreshToken(UserDetails userDetails) {
        Map<String, Object> extraClaims = new HashMap<>();
        if (userDetails instanceof User) {
            extraClaims.put("userId", ((User) userDetails).getId().toString());
        }
        return buildToken(extraClaims, userDetails, refreshExpiration, "REFRESH");
    }

    private String buildToken(
            Map<String, Object> extraClaims,
            UserDetails userDetails,
            long expiration,
            String tokenType) {

        String jti = UUID.randomUUID().toString();
        extraClaims.put("tokenType", tokenType);

        String token = Jwts
                .builder()
                .setClaims(extraClaims)
                .setId(jti)
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSignInKey(), SignatureAlgorithm.HS256)
                .compact();

        // Log token generation
        auditService.logSecurityEvent("TOKEN_GENERATED",
                "Token type: " + tokenType + ", JTI: " + jti, "INFO");

        return token;
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        final String jti = extractJti(token);

        // Check if token is blacklisted
        if (isTokenBlacklisted(jti)) {
            log.warn("Attempted use of blacklisted token: {}", jti);
            auditService.logSecurityEvent("BLACKLISTED_TOKEN_USE",
                    "JTI: " + jti, "WARNING");
            return false;
        }

        return (username.equals(userDetails.getUsername())) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    private Claims extractAllClaims(String token) {
        return Jwts
                .parserBuilder()
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private Key getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secretKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Revoke a token by adding it to the blacklist
     */
    @Transactional
    public void revokeToken(String token, String reason, String ipAddress) {
        try {
            String jti = extractJti(token);
            Date expiration = extractExpiration(token);
            String tokenType = extractClaim(token, claims -> claims.get("tokenType", String.class));
            String userIdStr = extractClaim(token, claims -> claims.get("userId", String.class));
            UUID userId = userIdStr != null ? UUID.fromString(userIdStr) : null;

            LocalDateTime expiresAt = expiration.toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();

            TokenBlacklist blacklistEntry = TokenBlacklist.builder()
                    .jti(jti)
                    .userId(userId)
                    .tokenType(tokenType != null ? tokenType : "UNKNOWN")
                    .expiresAt(expiresAt)
                    .revocationReason(reason)
                    .revokedByIp(ipAddress)
                    .build();

            tokenBlacklistRepository.save(blacklistEntry);

            auditService.logSecurityEvent("TOKEN_REVOKED",
                    "JTI: " + jti + ", Reason: " + reason, "INFO");
        } catch (Exception e) {
            log.error("Failed to revoke token", e);
            throw new RuntimeException("Token revocation failed", e);
        }
    }

    /**
     * Check if a token is blacklisted
     */
    public boolean isTokenBlacklisted(String jti) {
        return tokenBlacklistRepository.existsByJti(jti);
    }

    /**
     * Cleanup expired tokens from blacklist (runs daily at 2 AM)
     */
    @Scheduled(cron = "0 0 2 * * *")
    @Transactional
    public void cleanupExpiredTokens() {
        log.info("Starting cleanup of expired blacklisted tokens");
        tokenBlacklistRepository.deleteExpiredTokens(LocalDateTime.now());
        log.info("Completed cleanup of expired blacklisted tokens");
    }

    /**
     * Rotate refresh token (invalidate old, generate new)
     */
    @Transactional
    public String rotateRefreshToken(String oldRefreshToken, UserDetails userDetails, String ipAddress) {
        // Revoke old refresh token
        revokeToken(oldRefreshToken, "Token rotation", ipAddress);

        // Generate new refresh token
        return generateRefreshToken(userDetails);
    }
}
