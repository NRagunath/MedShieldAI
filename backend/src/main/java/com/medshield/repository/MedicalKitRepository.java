package com.medshield.repository;

import com.medshield.model.MedicalKit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MedicalKitRepository extends JpaRepository<MedicalKit, Long> {

    Optional<MedicalKit> findByUserId(Long userId);

    void deleteByUserId(Long userId);
}
