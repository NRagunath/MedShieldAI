package com.medshield.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.locationtech.jts.geom.Point;

import java.util.List;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SOSRequest {

    @NotNull(message = "Emergency type is required")
    private String emergencyType;

    @NotNull(message = "Location is required")
    private LocationDTO location;

    private List<Map<String, String>> symptoms;

    private int urgencyScore = 10;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class LocationDTO {
        private Double latitude;
        private Double longitude;
    }
}
