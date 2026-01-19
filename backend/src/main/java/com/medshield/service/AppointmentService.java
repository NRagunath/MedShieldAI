package com.medshield.service;

import com.medshield.dto.AppointmentDTO;
import com.medshield.dto.AppointmentRequest;
import com.medshield.model.Appointment;
import com.medshield.model.User;
import com.medshield.repository.AppointmentRepository;
import com.medshield.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;

    @Transactional
    public AppointmentDTO bookAppointment(UUID patientId, AppointmentRequest request) {
        // Check for conflicts
        boolean hasConflict = appointmentRepository.existsByDoctorIdAndScheduledTime(
                request.getDoctorId(),
                request.getScheduledTime());

        if (hasConflict) {
            throw new RuntimeException("This time slot is already booked");
        }

        // Create appointment
        Appointment appointment = Appointment.builder()
                .patientId(patientId)
                .doctorId(request.getDoctorId())
                .scheduledTime(request.getScheduledTime())
                .durationMinutes(request.getDurationMinutes())
                .consultationType(request.getConsultationType())
                .chiefComplaint(request.getChiefComplaint())
                .triageData(request.getTriageData())
                .status("SCHEDULED")
                .build();

        Appointment saved = appointmentRepository.save(appointment);

        return convertToDTO(saved);
    }

    public List<AppointmentDTO> getPatientAppointments(UUID patientId) {
        return appointmentRepository.findByPatientIdOrderByScheduledTimeDesc(patientId)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<AppointmentDTO> getDoctorAppointments(UUID doctorId, String status) {
        return appointmentRepository.findByDoctorIdAndStatusOrderByScheduledTime(doctorId, status)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<AppointmentDTO> getDoctorAppointmentsInRange(UUID doctorId, LocalDateTime start, LocalDateTime end) {
        return appointmentRepository.findDoctorAppointmentsInRange(doctorId, start, end)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public AppointmentDTO updateAppointmentStatus(UUID appointmentId, String status) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Appointment not found"));

        appointment.setStatus(status);
        Appointment updated = appointmentRepository.save(appointment);

        return convertToDTO(updated);
    }

    @Transactional
    public void cancelAppointment(UUID appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new RuntimeException("Appointment not found"));

        appointment.setStatus("CANCELLED");
        appointmentRepository.save(appointment);
    }

    private AppointmentDTO convertToDTO(Appointment appointment) {
        User patient = userRepository.findById(appointment.getPatientId()).orElse(null);
        User doctor = userRepository.findById(appointment.getDoctorId()).orElse(null);

        // Generate meeting link (in production, integrate with Jitsi/Twilio)
        String meetingLink = String.format("https://meet.medshield.com/%s", appointment.getId());

        return AppointmentDTO.builder()
                .id(appointment.getId())
                .patientId(appointment.getPatientId())
                .patientName(patient != null ? patient.getFullName() : "Unknown")
                .doctorId(appointment.getDoctorId())
                .doctorName(doctor != null ? doctor.getFullName() : "Unknown")
                .scheduledTime(appointment.getScheduledTime())
                .durationMinutes(appointment.getDurationMinutes())
                .status(appointment.getStatus())
                .consultationType(appointment.getConsultationType())
                .chiefComplaint(appointment.getChiefComplaint())
                .meetingLink(meetingLink)
                .build();
    }
}
