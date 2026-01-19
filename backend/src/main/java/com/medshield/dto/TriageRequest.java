package com.medshield.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TriageRequest {

    @NotEmpty(message = "Symptoms are required")
    private List<String> symptoms;

    private String chiefComplaint;

    private VitalSigns vitalSigns;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class VitalSigns {
        private Integer heartRate;
        private String bloodPressure;
        private Double temperature;
        private Integer respiratoryRate;
        private Integer oxygenSaturation;
    }
}
