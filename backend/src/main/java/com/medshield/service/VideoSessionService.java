package com.medshield.service;

import com.medshield.model.VideoSession;
import com.medshield.repository.VideoSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class VideoSessionService {

    private final VideoSessionRepository videoSessionRepository;

    /**
     * Create a new video session for an appointment
     */
    public VideoSession createVideoSession(Long appointmentId) {
        // Generate unique room name
        String roomName = generateRoomName(appointmentId);

        VideoSession session = new VideoSession();
        session.setAppointmentId(appointmentId);
        session.setRoomName(roomName);
        session.setStartTime(LocalDateTime.now());
        session.setStatus(VideoSession.SessionStatus.SCHEDULED);
        session.setParticipants("");

        VideoSession savedSession = videoSessionRepository.save(session);
        log.info("Created video session: {} for appointment: {}", roomName, appointmentId);

        return savedSession;
    }

    /**
     * Get video session by ID
     */
    public VideoSession getVideoSession(Long sessionId) {
        return videoSessionRepository.findById(sessionId)
                .orElseThrow(() -> new RuntimeException("Video session not found"));
    }

    /**
     * Get video session by room name
     */
    public VideoSession getVideoSessionByRoomName(String roomName) {
        return videoSessionRepository.findByRoomName(roomName)
                .orElseThrow(() -> new RuntimeException("Video session not found"));
    }

    /**
     * Get all sessions for an appointment
     */
    public List<VideoSession> getSessionsByAppointment(Long appointmentId) {
        return videoSessionRepository.findByAppointmentId(appointmentId);
    }

    /**
     * Start a video session (mark as active)
     */
    public VideoSession startSession(Long sessionId) {
        VideoSession session = getVideoSession(sessionId);
        session.setStatus(VideoSession.SessionStatus.ACTIVE);
        session.setStartTime(LocalDateTime.now());

        return videoSessionRepository.save(session);
    }

    /**
     * End a video session
     */
    public VideoSession endVideoSession(Long sessionId) {
        VideoSession session = getVideoSession(sessionId);
        session.setEndTime(LocalDateTime.now());
        session.setStatus(VideoSession.SessionStatus.COMPLETED);

        // Calculate duration
        if (session.getStartTime() != null && session.getEndTime() != null) {
            Duration duration = Duration.between(session.getStartTime(), session.getEndTime());
            session.setDuration((int) duration.getSeconds());
        }

        VideoSession updatedSession = videoSessionRepository.save(session);
        log.info("Ended video session: {}, duration: {} seconds", session.getRoomName(), session.getDuration());

        return updatedSession;
    }

    /**
     * Add participant to session
     */
    public VideoSession addParticipant(Long sessionId, String participantName) {
        VideoSession session = getVideoSession(sessionId);

        String currentParticipants = session.getParticipants();
        String updatedParticipants = currentParticipants.isEmpty()
                ? participantName
                : currentParticipants + "," + participantName;

        session.setParticipants(updatedParticipants);

        return videoSessionRepository.save(session);
    }

    /**
     * Cancel a video session
     */
    public VideoSession cancelSession(Long sessionId) {
        VideoSession session = getVideoSession(sessionId);
        session.setStatus(VideoSession.SessionStatus.CANCELLED);
        session.setEndTime(LocalDateTime.now());

        return videoSessionRepository.save(session);
    }

    /**
     * Get active sessions
     */
    public List<VideoSession> getActiveSessions() {
        return videoSessionRepository.findByStatus(VideoSession.SessionStatus.ACTIVE);
    }

    /**
     * Generate unique room name
     */
    private String generateRoomName(Long appointmentId) {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String randomStr = UUID.randomUUID().toString().substring(0, 8);
        return String.format("medshield-%d-%s-%s", appointmentId, timestamp, randomStr);
    }

    /**
     * Generate Jitsi JWT token (optional, for secure rooms)
     * This is a placeholder - implement if using Jitsi with authentication
     */
    public String generateJitsiToken(String roomName, String userName) {
        // TODO: Implement JWT token generation for Jitsi
        // This requires Jitsi App ID and Secret
        return null;
    }
}
