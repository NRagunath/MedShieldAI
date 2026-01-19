package com.medshield.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "video_sessions")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VideoSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long appointmentId;

    @Column(nullable = false, unique = true)
    private String roomName;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column
    private LocalDateTime endTime;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private SessionStatus status;

    @Column(columnDefinition = "TEXT")
    private String participants;

    @Column
    private Integer duration; // in seconds

    public enum SessionStatus {
        SCHEDULED,
        ACTIVE,
        COMPLETED,
        CANCELLED
    }

    @PrePersist
    protected void onCreate() {
        startTime = LocalDateTime.now();
        status = SessionStatus.SCHEDULED;
    }
}
