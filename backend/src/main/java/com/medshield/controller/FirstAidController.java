package com.medshield.controller;

import com.medshield.dto.ChatRequest;
import com.medshield.dto.ChatResponse;
import com.medshield.service.AIFirstAidService;
import com.medshield.service.OfflineAICacheService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/firstaid")
@RequiredArgsConstructor
public class FirstAidController {

    private final AIFirstAidService aiFirstAidService;
    private final OfflineAICacheService offlineAICacheService;

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        return ResponseEntity.ok(aiFirstAidService.getFirstAidGuidance(request));
    }

    @GetMapping("/cached/{emergencyType}")
    public ResponseEntity<ChatResponse> getCachedGuidance(@PathVariable String emergencyType) {
        return ResponseEntity.ok(aiFirstAidService.getCachedGuidance(emergencyType));
    }

    @GetMapping("/offline/{emergencyType}")
    public ResponseEntity<ChatResponse> getOfflineGuidance(
            @PathVariable String emergencyType,
            @RequestParam(defaultValue = "en") String language) {
        ChatResponse response = offlineAICacheService.getCachedOrGenerate(emergencyType, language);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/cache/stats")
    public ResponseEntity<Map<String, Object>> getCacheStats() {
        return ResponseEntity.ok(offlineAICacheService.getCacheStats());
    }

    @DeleteMapping("/cache/{emergencyType}")
    public ResponseEntity<Void> invalidateCache(
            @PathVariable String emergencyType,
            @RequestParam(defaultValue = "en") String language) {
        offlineAICacheService.invalidateCache(emergencyType, language);
        return ResponseEntity.noContent().build();
    }
}
