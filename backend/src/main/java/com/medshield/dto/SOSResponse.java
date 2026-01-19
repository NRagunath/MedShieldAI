package com.medshield.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SOSResponse {
    private UUID emergencyCaseId;
    private List<String> sentTo;
    private List<String> failedTo;
    private String message;
    private long timestamp;
}
