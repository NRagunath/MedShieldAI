package com.medshield.controller;

import com.medshield.dto.SOSRequest;
import com.medshield.dto.SOSResponse;
import com.medshield.service.EmergencySOSService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/emergency")
@RequiredArgsConstructor
public class EmergencyController {

    private final EmergencySOSService emergencySOSService;

    @PostMapping("/sos")
    public ResponseEntity<SOSResponse> sendSOS(
            @Valid @RequestBody SOSRequest request,
            Authentication authentication) {
        // Get user ID from authentication
        UUID userId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok(emergencySOSService.sendEmergencySOS(userId, request));
    }
}
