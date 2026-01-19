package com.medshield.repository;

import com.medshield.model.ConsentRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConsentRecordRepository extends JpaRepository<ConsentRecord, UUID> {

    List<ConsentRecord> findByUserId(UUID userId);

    List<ConsentRecord> findByUserIdAndConsentType(UUID userId, String consentType);

    @Query("SELECT c FROM ConsentRecord c WHERE c.userId = :userId AND c.consentType = :consentType AND c.granted = true AND (c.expiresAt IS NULL OR c.expiresAt > :now) AND c.revokedAt IS NULL ORDER BY c.grantedAt DESC")
    Optional<ConsentRecord> findActiveConsent(UUID userId, String consentType, LocalDateTime now);

    @Query("SELECT c FROM ConsentRecord c WHERE c.expiresAt < :now AND c.revokedAt IS NULL")
    List<ConsentRecord> findExpiredConsents(LocalDateTime now);
}
