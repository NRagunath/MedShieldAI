package com.medshield.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MedicalResourceDTO {
    private UUID id;
    private String name;
    private String type;
    private Double latitude;
    private Double longitude;
    private String address;
    private String phone;
    private List<String> services;
    private Map<String, Object> operatingHours;
    private Double distance; // Distance in km from user
}
