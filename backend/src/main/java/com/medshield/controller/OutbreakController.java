package com.medshield.controller;

import com.medshield.model.DiseaseOutbreak;
import com.medshield.service.DiseaseOutbreakService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/outbreaks")
@RequiredArgsConstructor
public class OutbreakController {

    private final DiseaseOutbreakService diseaseOutbreakService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'DOCTOR')")
    public ResponseEntity<List<DiseaseOutbreak>> getActiveOutbreaks() {
        return ResponseEntity.ok(diseaseOutbreakService.getActiveOutbreaks());
    }

    @GetMapping("/nearby")
    public ResponseEntity<List<DiseaseOutbreak>> getOutbreaksNearby(
            @RequestParam Double latitude,
            @RequestParam Double longitude,
            @RequestParam(defaultValue = "50") Double radiusKm) {
        return ResponseEntity.ok(diseaseOutbreakService.getOutbreaksNearLocation(latitude, longitude, radiusKm));
    }

    @PostMapping("/detect")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> triggerDetection() {
        diseaseOutbreakService.detectOutbreaks();
        return ResponseEntity.ok().build();
    }
}
