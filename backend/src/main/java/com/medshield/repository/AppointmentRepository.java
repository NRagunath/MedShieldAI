package com.medshield.repository;

import com.medshield.model.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    List<Appointment> findByPatientIdOrderByScheduledTimeDesc(UUID patientId);

    List<Appointment> findByDoctorIdAndStatusOrderByScheduledTime(UUID doctorId, String status);

    @Query("SELECT a FROM Appointment a WHERE a.doctorId = :doctorId " +
            "AND a.scheduledTime BETWEEN :start AND :end " +
            "AND a.status != 'CANCELLED'")
    List<Appointment> findDoctorAppointmentsInRange(
            @Param("doctorId") UUID doctorId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END FROM Appointment a " +
            "WHERE a.doctorId = :doctorId " +
            "AND a.scheduledTime = :scheduledTime " +
            "AND a.status != 'CANCELLED'")
    boolean existsByDoctorIdAndScheduledTime(
            @Param("doctorId") UUID doctorId,
            @Param("scheduledTime") LocalDateTime scheduledTime);
}
