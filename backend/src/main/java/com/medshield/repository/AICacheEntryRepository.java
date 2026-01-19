package com.medshield.repository;

import com.medshield.model.AICacheEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AICacheEntryRepository extends JpaRepository<AICacheEntry, Long> {

    Optional<AICacheEntry> findByCacheKey(String cacheKey);

    List<AICacheEntry> findByEmergencyType(String emergencyType);

    List<AICacheEntry> findByLanguage(String language);

    @Query("SELECT a FROM AICacheEntry a WHERE a.emergencyType = :emergencyType AND a.language = :language")
    Optional<AICacheEntry> findByEmergencyTypeAndLanguage(
            @Param("emergencyType") String emergencyType,
            @Param("language") String language);

    @Query("SELECT a FROM AICacheEntry a ORDER BY a.hitCount DESC")
    List<AICacheEntry> findMostAccessed();

    @Query("SELECT a FROM AICacheEntry a WHERE a.lastAccessedAt < :threshold")
    List<AICacheEntry> findStaleEntries(@Param("threshold") LocalDateTime threshold);
}
