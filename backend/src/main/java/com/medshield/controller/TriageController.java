package com.medshield.controller;

import com.medshield.dto.TriageRequest;
import com.medshield.dto.TriageResponse;
import com.medshield.model.TriageAssessment;
import com.medshield.service.TriageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/triage")
@RequiredArgsConstructor
public class TriageController {

    private final TriageService triageService;

    @PostMapping("/assess")
    public ResponseEntity<TriageResponse> assessSymptoms(
            @Valid @RequestBody TriageRequest request,
            Authentication authentication) {
        Long userId = authentication != null ? getUserIdFromAuth(authentication) : null;
        return ResponseEntity.ok(triageService.assessSymptoms(request, userId));
    }

    @GetMapping("/history")
    public ResponseEntity<List<TriageAssessment>> getTriageHistory(Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(401).build();
        }

        Long userId = getUserIdFromAuth(authentication);
        List<TriageAssessment> history = triageService.getUserHistory(userId);
        return ResponseEntity.ok(history);
    }

    private Long getUserIdFromAuth(Authentication authentication) {
        // Extract user ID from authentication principal
        // This depends on your security configuration
        return 1L; // Placeholder - implement based on your User model
    }
}
