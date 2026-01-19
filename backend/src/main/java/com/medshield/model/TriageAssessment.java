package com.medshield.model;

import io.hypersistence.utils.hibernate.type.json.JsonType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Type;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "triage_assessments", indexes = {
        @Index(name = "idx_user_id", columnList = "user_id"),
        @Index(name = "idx_created_at", columnList = "created_at"),
        @Index(name = "idx_urgency_score", columnList = "combined_urgency_score")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TriageAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Type(JsonType.class)
    @Column(name = "symptoms", columnDefinition = "jsonb", nullable = false)
    private List<String> symptoms;

    @Type(JsonType.class)
    @Column(name = "vital_signs", columnDefinition = "jsonb")
    private Map<String, Object> vitalSigns;

    @Column(name = "chief_complaint", columnDefinition = "text")
    private String chiefComplaint;

    @Column(name = "rule_based_score")
    private Integer ruleBasedScore;

    @Column(name = "ai_score")
    private Integer aiScore;

    @Column(name = "combined_urgency_score")
    private Integer combinedUrgencyScore;

    @Column(name = "urgency_level", length = 50)
    private String urgencyLevel;

    @Column(name = "ai_reasoning", columnDefinition = "text")
    private String aiReasoning;

    @Column(name = "recommended_action", columnDefinition = "text")
    private String recommendedAction;

    @Column(name = "recommended_specialty", length = 100)
    private String recommendedSpecialty;

    @Type(JsonType.class)
    @Column(name = "possible_conditions", columnDefinition = "jsonb")
    private List<String> possibleConditions;

    @Column(name = "confidence_score")
    private Double confidenceScore;

    @Column(name = "requires_immediate_attention")
    private Boolean requiresImmediateAttention;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
