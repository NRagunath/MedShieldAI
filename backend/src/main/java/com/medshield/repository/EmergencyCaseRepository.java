package com.medshield.repository;

import com.medshield.model.EmergencyCase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EmergencyCaseRepository extends JpaRepository<EmergencyCase, UUID> {

    List<EmergencyCase> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<EmergencyCase> findByStatus(String status);
}
