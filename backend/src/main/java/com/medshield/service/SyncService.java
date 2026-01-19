package com.medshield.service;

import com.medshield.dto.SyncRequest;
import com.medshield.model.SyncMetadata;
import com.medshield.repository.SyncMetadataRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SyncService {

    private final SyncMetadataRepository syncMetadataRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public List<SyncMetadata> processPush(List<SyncRequest> changes) {
        List<SyncMetadata> results = new ArrayList<>();

        for (SyncRequest change : changes) {
            try {
                // 1. Check for conflict (server version vs client version)
                // In a real implementation, we would lock the entity row here

                SyncMetadata metadata = SyncMetadata.builder()
                        .userId(change.getUserId())
                        .deviceId(change.getDeviceId())
                        .entityType(change.getEntityType())
                        .entityId(change.getEntityId())
                        .entityData(change.getData())
                        .version(change.getVersion())
                        .operation(change.getOperation())
                        .synced(true)
                        .clientTimestamp(change.getClientTimestamp())
                        .syncedAt(LocalDateTime.now())
                        .build();

                // Here we would effectively apply the change to the actual entity table (Users,
                // Appointments, etc.)
                // For now, we are just storing the metadata log as requested by the initial
                // "Data Sync" task
                // In a full implementation, we would use a Strategy pattern or switch-case to
                // updates the actual tables

                metadata = syncMetadataRepository.save(metadata);
                results.add(metadata);

            } catch (Exception e) {
                log.error("Failed to sync item: {} {}", change.getEntityType(), change.getEntityId(), e);
                // We might want to return an error status for this specific item,
                // but for now we just log and skip to allow partial success
            }
        }

        return results;
    }

    @Transactional(readOnly = true)
    public List<SyncMetadata> getChangesSince(UUID userId, LocalDateTime lastSyncTime) {
        return syncMetadataRepository.findChangesSince(userId, lastSyncTime);
    }
}
