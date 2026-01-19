package com.medshield.controller;

import com.medshield.dto.MedicalKitRequest;
import com.medshield.dto.MedicalKitResponse;
import com.medshield.model.MedicalKit;
import com.medshield.service.MedicalKitCheckerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/medical-kit")
@RequiredArgsConstructor
public class MedicalKitController {

    private final MedicalKitCheckerService medicalKitCheckerService;

    @PostMapping("/analyze")
    public ResponseEntity<MedicalKitResponse> analyzeKit(
            @Valid @RequestBody MedicalKitRequest request,
            Authentication authentication) {

        Long userId = authentication != null ? getUserIdFromAuth(authentication) : null;
        MedicalKitResponse response = medicalKitCheckerService.analyzeKit(request, userId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/user")
    public ResponseEntity<MedicalKit> getUserKit(Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(401).build();
        }

        Long userId = getUserIdFromAuth(authentication);
        Optional<MedicalKit> kit = medicalKitCheckerService.getUserKit(userId);

        return kit.map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/recommendations")
    public ResponseEntity<MedicalKitResponse> getStandardRecommendations(
            @RequestParam(required = false, defaultValue = "SUBURBAN") String locationType,
            @RequestParam(required = false, defaultValue = "4") Integer familySize) {

        // Create empty kit request to get recommendations
        MedicalKitRequest request = MedicalKitRequest.builder()
                .items(java.util.List.of())
                .locationType(locationType)
                .familySize(familySize)
                .build();

        MedicalKitResponse response = medicalKitCheckerService.analyzeKit(request, null);
        return ResponseEntity.ok(response);
    }

    private Long getUserIdFromAuth(Authentication authentication) {
        // Extract user ID from authentication principal
        // This depends on your security configuration
        return 1L; // Placeholder - implement based on your User model
    }
}
