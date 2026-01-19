package com.medshield.controller;

import com.medshield.model.VideoSession;
import com.medshield.service.VideoSessionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/video")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class VideoSessionController {

    private final VideoSessionService videoSessionService;

    @PostMapping("/sessions")
    public ResponseEntity<?> createSession(@RequestBody Map<String, Long> request) {
        try {
            Long appointmentId = request.get("appointmentId");

            if (appointmentId == null) {
                Map<String, Object> error = new HashMap<>();
                error.put("success", false);
                error.put("message", "Appointment ID is required");
                return ResponseEntity.badRequest().body(error);
            }

            VideoSession session = videoSessionService.createVideoSession(appointmentId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Video session created");
            response.put("session", session);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Failed to create session: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<?> getSession(@PathVariable Long sessionId) {
        try {
            VideoSession session = videoSessionService.getVideoSession(sessionId);
            return ResponseEntity.ok(session);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Session not found");

            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
    }

    @GetMapping("/sessions/room/{roomName}")
    public ResponseEntity<?> getSessionByRoom(@PathVariable String roomName) {
        try {
            VideoSession session = videoSessionService.getVideoSessionByRoomName(roomName);
            return ResponseEntity.ok(session);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Session not found");

            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
        }
    }

    @GetMapping("/sessions/appointment/{appointmentId}")
    public ResponseEntity<?> getSessionsByAppointment(@PathVariable Long appointmentId) {
        try {
            List<VideoSession> sessions = videoSessionService.getSessionsByAppointment(appointmentId);
            return ResponseEntity.ok(sessions);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to retrieve sessions");
        }
    }

    @PutMapping("/sessions/{sessionId}/start")
    public ResponseEntity<?> startSession(@PathVariable Long sessionId) {
        try {
            VideoSession session = videoSessionService.startSession(sessionId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Session started");
            response.put("session", session);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Failed to start session: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @PutMapping("/sessions/{sessionId}/end")
    public ResponseEntity<?> endSession(@PathVariable Long sessionId) {
        try {
            VideoSession session = videoSessionService.endVideoSession(sessionId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Session ended");
            response.put("session", session);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Failed to end session: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @PutMapping("/sessions/{sessionId}/cancel")
    public ResponseEntity<?> cancelSession(@PathVariable Long sessionId) {
        try {
            VideoSession session = videoSessionService.cancelSession(sessionId);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Session cancelled");
            response.put("session", session);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Failed to cancel session: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @PostMapping("/sessions/{sessionId}/participants")
    public ResponseEntity<?> addParticipant(
            @PathVariable Long sessionId,
            @RequestBody Map<String, String> request) {
        try {
            String participantName = request.get("participantName");
            VideoSession session = videoSessionService.addParticipant(sessionId, participantName);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Participant added");
            response.put("session", session);

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Failed to add participant: " + e.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error);
        }
    }

    @GetMapping("/sessions/active")
    public ResponseEntity<?> getActiveSessions() {
        try {
            List<VideoSession> sessions = videoSessionService.getActiveSessions();
            return ResponseEntity.ok(sessions);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to retrieve active sessions");
        }
    }
}
