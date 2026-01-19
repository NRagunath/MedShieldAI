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
public class SyncRequest {
    private UUID userId;
    private String deviceId;
    private String entityType;
    private UUID entityId;
    private String operation;
    private Map<String, Object> data;
    private Long version;
    private LocalDateTime clientTimestamp;
}
