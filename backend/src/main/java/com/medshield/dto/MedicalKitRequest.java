package com.medshield.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MedicalKitRequest {

    @NotEmpty(message = "Kit items are required")
    private List<KitItemDTO> items;

    private String locationType; // RURAL, URBAN, SUBURBAN

    private Integer familySize;

    private List<String> specialConditions;

    private List<String> imageUrls;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class KitItemDTO {
        private String name;
        private Integer quantity;
        private String category; // MEDICATION, BANDAGE, TOOL, SUPPLY
        private String expiryDate;
        private String notes;
    }
}
