package com.medshield.repository;

import com.medshield.model.VideoSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VideoSessionRepository extends JpaRepository<VideoSession, Long> {

    Optional<VideoSession> findByRoomName(String roomName);

    List<VideoSession> findByAppointmentId(Long appointmentId);

    List<VideoSession> findByStatus(VideoSession.SessionStatus status);
}
