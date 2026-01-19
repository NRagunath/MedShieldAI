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
public class MedicalKitResponse {

    private Integer completenessScore; // 0-100

    private List<MissingItem> missingItems;

    private List<String> recommendations;

    private String analysisSummary;

    private List<ExpiringItem> expiringItems;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MissingItem {
        private String itemName;
        private String category;
        private String priority; // CRITICAL, HIGH, MEDIUM, LOW
        private String reason;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ExpiringItem {
        private String itemName;
        private String expiryDate;
        private Integer daysUntilExpiry;
    }
}
