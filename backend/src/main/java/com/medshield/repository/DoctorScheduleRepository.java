package com.medshield.repository;

import com.medshield.model.DoctorSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

@Repository
public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, UUID> {

    List<DoctorSchedule> findByDoctorIdAndIsAvailableTrue(UUID doctorId);

    List<DoctorSchedule> findByDoctorIdAndDayOfWeekAndIsAvailableTrue(
            UUID doctorId,
            DayOfWeek dayOfWeek);
}
