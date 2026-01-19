package com.medshield.model;

import io.hypersistence.utils.hibernate.type.json.JsonBinaryType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Type;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "consent_records", indexes = {
        @Index(name = "idx_consent_records_user_id", columnList = "userId"),
        @Index(name = "idx_consent_records_type", columnList = "consentType")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class ConsentRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String consentType; // DATA_SHARING, TREATMENT, RESEARCH, THIRD_PARTY_ACCESS

    @Column(nullable = false)
    private Boolean granted;

    @Type(JsonBinaryType.class)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> consentDetails;

    private String ipAddress;

    private LocalDateTime expiresAt;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime grantedAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    private LocalDateTime revokedAt;

    private String revocationReason;
}
