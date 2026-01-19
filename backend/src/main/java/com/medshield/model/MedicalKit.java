package com.medshield.model;

import io.hypersistence.utils.hibernate.type.json.JsonType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Type;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "medical_kits")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MedicalKit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Type(JsonType.class)
    @Column(columnDefinition = "jsonb", nullable = false)
    private List<KitItem> items;

    @Column(name = "completeness_score")
    private Integer completenessScore;

    @Column(name = "location_type", length = 50)
    private String locationType; // RURAL, URBAN, SUBURBAN

    @Column(name = "family_size")
    private Integer familySize;

    @Type(JsonType.class)
    @Column(name = "special_conditions", columnDefinition = "jsonb")
    private List<String> specialConditions;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KitItem {
        private String name;
        private Integer quantity;
        private String category; // MEDICATION, BANDAGE, TOOL, SUPPLY
        private String expiryDate;
        private String notes;
    }
}
