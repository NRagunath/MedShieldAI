package com.medshield.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SyncResponse {
    private List<SyncItem> serverChanges;
    private List<ConflictItem> conflicts;
    private LocalDateTime syncTime;
    private int itemsSynced;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SyncItem {
        private String entityType;
        private String entityId;
        private Map<String, Object> data;
        private String operation;
        private Long version;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ConflictItem {
        private String entityType;
        private String entityId;
        private Map<String, Object> clientData;
        private Map<String, Object> serverData;
        private String resolution;
    }
}
