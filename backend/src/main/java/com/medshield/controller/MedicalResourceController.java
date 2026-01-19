package com.medshield.controller;

import com.medshield.dto.MedicalResourceDTO;
import com.medshield.dto.NearbyResourceRequest;
import com.medshield.service.MedicalResourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
public class MedicalResourceController {

    private final MedicalResourceService medicalResourceService;

    @PostMapping("/nearby")
    public ResponseEntity<List<MedicalResourceDTO>> findNearby(@Valid @RequestBody NearbyResourceRequest request) {
        return ResponseEntity.ok(medicalResourceService.findNearbyResources(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<MedicalResourceDTO> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(medicalResourceService.getResourceById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MedicalResourceDTO> create(@Valid @RequestBody MedicalResourceDTO dto) {
        return ResponseEntity.ok(medicalResourceService.createResource(dto));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MedicalResourceDTO> update(
            @PathVariable UUID id,
            @Valid @RequestBody MedicalResourceDTO dto) {
        return ResponseEntity.ok(medicalResourceService.updateResource(id, dto));
    }
}
