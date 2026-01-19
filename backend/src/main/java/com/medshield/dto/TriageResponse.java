package com.medshield.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TriageResponse {
    private int urgencyScore; // 1-10
    private String urgencyLevel; // LOW, MEDIUM, HIGH, CRITICAL
    private String recommendedAction;
    private List<String> possibleConditions;
    private String recommendedSpecialty;
    private boolean requiresImmediateAttention;
    private String aiReasoning;
    private Double confidenceScore;
    private String detailedAssessment;
    private List<String> alternativeDiagnoses;
}
