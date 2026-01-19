package com.medshield.repository;

import com.medshield.model.TriageAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TriageAssessmentRepository extends JpaRepository<TriageAssessment, Long> {

    List<TriageAssessment> findByUserIdOrderByCreatedAtDesc(Long userId);

    @Query("SELECT t FROM TriageAssessment t WHERE t.user.id = :userId AND t.createdAt >= :since ORDER BY t.createdAt DESC")
    List<TriageAssessment> findRecentByUserId(
            @Param("userId") Long userId,
            @Param("since") LocalDateTime since);

    @Query("SELECT t FROM TriageAssessment t WHERE t.combinedUrgencyScore >= :minScore ORDER BY t.createdAt DESC")
    List<TriageAssessment> findHighUrgencyCases(@Param("minScore") Integer minScore);

    @Query("SELECT COUNT(t) FROM TriageAssessment t WHERE t.requiresImmediateAttention = true AND t.createdAt >= :since")
    Long countCriticalCasesSince(@Param("since") LocalDateTime since);
}
