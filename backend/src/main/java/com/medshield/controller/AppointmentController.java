package com.medshield.controller;

import com.medshield.dto.AppointmentDTO;
import com.medshield.dto.AppointmentRequest;
import com.medshield.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    @PostMapping
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<AppointmentDTO> bookAppointment(
            @Valid @RequestBody AppointmentRequest request,
            Authentication authentication) {
        UUID patientId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(appointmentService.bookAppointment(patientId, request));
    }

    @GetMapping("/patient")
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<List<AppointmentDTO>> getPatientAppointments(Authentication authentication) {
        UUID patientId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(appointmentService.getPatientAppointments(patientId));
    }

    @GetMapping("/doctor")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<List<AppointmentDTO>> getDoctorAppointments(
            @RequestParam(defaultValue = "SCHEDULED") String status,
            Authentication authentication) {
        UUID doctorId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(appointmentService.getDoctorAppointments(doctorId, status));
    }

    @GetMapping("/doctor/range")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<List<AppointmentDTO>> getDoctorAppointmentsInRange(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            Authentication authentication) {
        UUID doctorId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(appointmentService.getDoctorAppointmentsInRange(doctorId, start, end));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<AppointmentDTO> updateStatus(
            @PathVariable UUID id,
            @RequestParam String status) {
        return ResponseEntity.ok(appointmentService.updateAppointmentStatus(id, status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelAppointment(@PathVariable UUID id) {
        appointmentService.cancelAppointment(id);
        return ResponseEntity.noContent().build();
    }
}
