package com.medshield.repository;

import com.medshield.model.MedicalResource;
import org.locationtech.jts.geom.Point;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MedicalResourceRepository extends JpaRepository<MedicalResource, UUID> {

    @Query(value = "SELECT * FROM medical_resources " +
            "WHERE ST_DWithin(location, :location, :radiusMeters) " +
            "AND (:type IS NULL OR type = :type) " +
            "ORDER BY ST_Distance(location, :location)", nativeQuery = true)
    List<MedicalResource> findNearbyResources(
            @Param("location") Point location,
            @Param("radiusMeters") double radiusMeters,
            @Param("type") String type);

    List<MedicalResource> findByType(String type);
}
