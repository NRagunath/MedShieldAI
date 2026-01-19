package com.medshield.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {

    private UUID id;
    private UUID userId;
    private String action;
    private String resourceType;
    private UUID resourceId;
    private String ipAddress;
    private String userAgent;
    private Map<String, Object> requestData;
    private Map<String, Object> responseData;
    private Boolean success;
    private String errorMessage;
    private LocalDateTime timestamp;
    private String severity;
}
