package com.medshield.repository;

import com.medshield.model.DiseaseOutbreak;
import org.locationtech.jts.geom.Point;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface DiseaseOutbreakRepository extends JpaRepository<DiseaseOutbreak, UUID> {

    List<DiseaseOutbreak> findByStatus(String status);

    @Query(value = "SELECT * FROM disease_outbreaks " +
            "WHERE ST_DWithin(location, :location, :radiusMeters) " +
            "AND status = 'ACTIVE'", nativeQuery = true)
    List<DiseaseOutbreak> findActiveOutbreaksNearLocation(
            @Param("location") Point location,
            @Param("radiusMeters") double radiusMeters);
}
