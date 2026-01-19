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
public class ChatResponse {
    private String message;
    private int urgencyScore;
    private long timestamp;
    private boolean offline;
    private Double confidenceScore;
    private List<String> sources;
    private List<String> followUpQuestions;
    private List<String> relatedResources;
}
