package com.medshield.model;

import io.hypersistence.utils.hibernate.type.json.JsonType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Type;

import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "ai_cache_entries", indexes = {
        @Index(name = "idx_cache_key", columnList = "cache_key"),
        @Index(name = "idx_emergency_type", columnList = "emergency_type"),
        @Index(name = "idx_language", columnList = "language")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AICacheEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cache_key", unique = true, nullable = false, length = 255)
    private String cacheKey;

    @Type(JsonType.class)
    @Column(name = "cached_response", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> cachedResponse;

    @Column(name = "emergency_type", length = 100)
    private String emergencyType;

    @Column(name = "language", length = 10)
    private String language;

    @Column(name = "hit_count")
    @Builder.Default
    private Long hitCount = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "last_accessed_at")
    private LocalDateTime lastAccessedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        lastAccessedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public void incrementHitCount() {
        this.hitCount++;
        this.lastAccessedAt = LocalDateTime.now();
    }
}
