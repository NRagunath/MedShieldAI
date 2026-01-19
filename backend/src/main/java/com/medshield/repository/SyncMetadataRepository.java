package com.medshield.repository;

import com.medshield.model.SyncMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SyncMetadataRepository extends JpaRepository<SyncMetadata, UUID> {

        Optional<SyncMetadata> findFirstByEntityTypeAndEntityIdOrderByVersionDesc(String entityType, UUID entityId);

        @Query("SELECT s FROM SyncMetadata s WHERE s.userId = :userId AND " +
                        "(cast(:lastSyncTime as timestamp) IS NULL OR s.updatedAt > :lastSyncTime) " +
                        "ORDER BY s.updatedAt ASC")
        List<SyncMetadata> findChangesSince(@Param("userId") UUID userId,
                        @Param("lastSyncTime") LocalDateTime lastSyncTime);

        List<SyncMetadata> findByUserIdAndSyncedFalse(UUID userId);
}
