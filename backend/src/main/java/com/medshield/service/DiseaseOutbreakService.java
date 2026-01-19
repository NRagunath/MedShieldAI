package com.medshield.service;

import com.medshield.model.DiseaseOutbreak;
import com.medshield.model.EmergencyCase;
import com.medshield.repository.DiseaseOutbreakRepository;
import com.medshield.repository.EmergencyCaseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DiseaseOutbreakService {

    private final EmergencyCaseRepository emergencyCaseRepository;
    private final DiseaseOutbreakRepository diseaseOutbreakRepository;
    private final GeometryFactory geometryFactory = new GeometryFactory();

    private static final int OUTBREAK_THRESHOLD = 5; // Minimum cases to trigger outbreak
    private static final double CLUSTER_RADIUS_KM = 5.0; // Radius for clustering

    @Scheduled(cron = "0 0 */6 * * *") // Run every 6 hours
    @Transactional
    public void detectOutbreaks() {
        log.info("Running outbreak detection...");

        // Get recent active emergency cases (last 7 days)
        List<EmergencyCase> recentCases = emergencyCaseRepository.findByStatus("ACTIVE");

        // Group by symptoms and location
        Map<String, List<EmergencyCase>> symptomClusters = clusterBySymptoms(recentCases);

        for (Map.Entry<String, List<EmergencyCase>> entry : symptomClusters.entrySet()) {
            String symptomPattern = entry.getKey();
            List<EmergencyCase> cases = entry.getValue();

            if (cases.size() >= OUTBREAK_THRESHOLD) {
                // Detect geographic clusters
                List<GeographicCluster> geoClusters = detectGeographicClusters(cases);

                for (GeographicCluster cluster : geoClusters) {
                    if (cluster.getCaseCount() >= OUTBREAK_THRESHOLD) {
                        createOrUpdateOutbreak(symptomPattern, cluster);
                    }
                }
            }
        }

        log.info("Outbreak detection completed");
    }

    private Map<String, List<EmergencyCase>> clusterBySymptoms(List<EmergencyCase> cases) {
        Map<String, List<EmergencyCase>> clusters = new HashMap<>();

        for (EmergencyCase emergencyCase : cases) {
            if (emergencyCase.getSymptoms() != null && !emergencyCase.getSymptoms().isEmpty()) {
                // Create a symptom signature
                List<String> symptoms = emergencyCase.getSymptoms().stream()
                        .map(s -> s.get("symptom"))
                        .filter(Objects::nonNull)
                        .sorted()
                        .collect(Collectors.toList());

                String signature = String.join(",", symptoms);

                clusters.computeIfAbsent(signature, k -> new ArrayList<>()).add(emergencyCase);
            }
        }

        return clusters;
    }

    private List<GeographicCluster> detectGeographicClusters(List<EmergencyCase> cases) {
        List<GeographicCluster> clusters = new ArrayList<>();

        // Simple clustering: group cases within CLUSTER_RADIUS_KM
        List<EmergencyCase> remaining = new ArrayList<>(cases);

        while (!remaining.isEmpty()) {
            EmergencyCase seed = remaining.remove(0);
            GeographicCluster cluster = new GeographicCluster();
            cluster.setCenterPoint(seed.getLocation());
            cluster.addCase(seed);

            // Find nearby cases
            Iterator<EmergencyCase> iterator = remaining.iterator();
            while (iterator.hasNext()) {
                EmergencyCase candidate = iterator.next();
                double distance = calculateDistance(
                        seed.getLocation().getY(), seed.getLocation().getX(),
                        candidate.getLocation().getY(), candidate.getLocation().getX());

                if (distance <= CLUSTER_RADIUS_KM) {
                    cluster.addCase(candidate);
                    iterator.remove();
                }
            }

            if (cluster.getCaseCount() >= OUTBREAK_THRESHOLD) {
                clusters.add(cluster);
            }
        }

        return clusters;
    }

    @Transactional
    private void createOrUpdateOutbreak(String symptomPattern, GeographicCluster cluster) {
        // Check if outbreak already exists for this location
        List<DiseaseOutbreak> existingOutbreaks = diseaseOutbreakRepository
                .findActiveOutbreaksNearLocation(cluster.getCenterPoint(), CLUSTER_RADIUS_KM * 1000);

        if (existingOutbreaks.isEmpty()) {
            // Create new outbreak
            DiseaseOutbreak outbreak = DiseaseOutbreak.builder()
                    .diseaseName("Suspected Outbreak - " + symptomPattern.split(",")[0])
                    .location(cluster.getCenterPoint())
                    .locationName("Cluster detected")
                    .caseCount(cluster.getCaseCount())
                    .commonSymptoms(Arrays.asList(symptomPattern.split(",")))
                    .severity(determineSeverity(cluster.getCaseCount()))
                    .status("ACTIVE")
                    .build();

            diseaseOutbreakRepository.save(outbreak);
            log.warn("New disease outbreak detected: {} cases with symptoms: {}",
                    cluster.getCaseCount(), symptomPattern);
        } else {
            // Update existing outbreak
            DiseaseOutbreak existing = existingOutbreaks.get(0);
            existing.setCaseCount(existing.getCaseCount() + cluster.getCaseCount());
            existing.setSeverity(determineSeverity(existing.getCaseCount()));
            diseaseOutbreakRepository.save(existing);
            log.info("Updated outbreak: {} total cases", existing.getCaseCount());
        }
    }

    private String determineSeverity(int caseCount) {
        if (caseCount >= 20)
            return "CRITICAL";
        if (caseCount >= 10)
            return "HIGH";
        if (caseCount >= 5)
            return "MEDIUM";
        return "LOW";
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

    // Helper class for geographic clustering
    private static class GeographicCluster {
        private Point centerPoint;
        private List<EmergencyCase> cases = new ArrayList<>();

        public void setCenterPoint(Point point) {
            this.centerPoint = point;
        }

        public Point getCenterPoint() {
            return centerPoint;
        }

        public void addCase(EmergencyCase emergencyCase) {
            cases.add(emergencyCase);
        }

        public int getCaseCount() {
            return cases.size();
        }
    }

    public List<DiseaseOutbreak> getActiveOutbreaks() {
        return diseaseOutbreakRepository.findByStatus("ACTIVE");
    }

    public List<DiseaseOutbreak> getOutbreaksNearLocation(double latitude, double longitude, double radiusKm) {
        Point location = geometryFactory.createPoint(new Coordinate(longitude, latitude));
        location.setSRID(4326);
        return diseaseOutbreakRepository.findActiveOutbreaksNearLocation(location, radiusKm * 1000);
    }
}
