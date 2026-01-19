package com.medshield.service;

import com.medshield.dto.MedicalResourceDTO;
import com.medshield.dto.NearbyResourceRequest;
import com.medshield.model.MedicalResource;
import com.medshield.repository.MedicalResourceRepository;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MedicalResourceService {

    private final MedicalResourceRepository medicalResourceRepository;
    private final GeometryFactory geometryFactory = new GeometryFactory();

    public List<MedicalResourceDTO> findNearbyResources(NearbyResourceRequest request) {
        Point userLocation = geometryFactory.createPoint(
                new Coordinate(request.getLongitude(), request.getLatitude()));
        userLocation.setSRID(4326);

        List<MedicalResource> resources = medicalResourceRepository.findNearbyResources(
                userLocation,
                request.getRadiusKm() * 1000, // Convert km to meters
                request.getType());

        return resources.stream()
                .map(resource -> convertToDTO(resource, userLocation))
                .collect(Collectors.toList());
    }

    public MedicalResourceDTO getResourceById(UUID id) {
        MedicalResource resource = medicalResourceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Resource not found"));
        return convertToDTO(resource, null);
    }

    @Transactional
    public MedicalResourceDTO createResource(MedicalResourceDTO dto) {
        MedicalResource resource = convertToEntity(dto);
        MedicalResource saved = medicalResourceRepository.save(resource);
        return convertToDTO(saved, null);
    }

    @Transactional
    public MedicalResourceDTO updateResource(UUID id, MedicalResourceDTO dto) {
        MedicalResource existing = medicalResourceRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Resource not found"));

        existing.setName(dto.getName());
        existing.setType(dto.getType());
        existing.setAddress(dto.getAddress());
        existing.setPhone(dto.getPhone());
        existing.setServices(dto.getServices());
        existing.setOperatingHours(dto.getOperatingHours());

        if (dto.getLatitude() != null && dto.getLongitude() != null) {
            Point location = geometryFactory.createPoint(
                    new Coordinate(dto.getLongitude(), dto.getLatitude()));
            location.setSRID(4326);
            existing.setLocation(location);
        }

        MedicalResource updated = medicalResourceRepository.save(existing);
        return convertToDTO(updated, null);
    }

    private MedicalResourceDTO convertToDTO(MedicalResource resource, Point userLocation) {
        MedicalResourceDTO dto = MedicalResourceDTO.builder()
                .id(resource.getId())
                .name(resource.getName())
                .type(resource.getType())
                .latitude(resource.getLocation().getY())
                .longitude(resource.getLocation().getX())
                .address(resource.getAddress())
                .phone(resource.getPhone())
                .services(resource.getServices())
                .operatingHours(resource.getOperatingHours())
                .build();

        // Calculate distance if user location provided
        if (userLocation != null) {
            double distance = calculateDistance(
                    userLocation.getY(), userLocation.getX(),
                    resource.getLocation().getY(), resource.getLocation().getX());
            dto.setDistance(distance);
        }

        return dto;
    }

    private MedicalResource convertToEntity(MedicalResourceDTO dto) {
        Point location = geometryFactory.createPoint(
                new Coordinate(dto.getLongitude(), dto.getLatitude()));
        location.setSRID(4326);

        return MedicalResource.builder()
                .name(dto.getName())
                .type(dto.getType())
                .location(location)
                .address(dto.getAddress())
                .phone(dto.getPhone())
                .services(dto.getServices())
                .operatingHours(dto.getOperatingHours())
                .build();
    }

    private double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final int R = 6371; // Earth's radius in km
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }
}
