package com.medshield.controller;

import com.medshield.dto.SyncRequest;
import com.medshield.model.SyncMetadata;
import com.medshield.service.SyncService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/sync")
@RequiredArgsConstructor
@Tag(name = "Sync", description = "Endpoints for offline data synchronization")
public class SyncController {

    private final SyncService syncService;

    @PostMapping("/push")
    @Operation(summary = "Push local changes to server")
    public ResponseEntity<List<SyncMetadata>> pushChanges(@RequestBody List<SyncRequest> changes) {
        return ResponseEntity.ok(syncService.processPush(changes));
    }

    @GetMapping("/pull")
    @Operation(summary = "Pull server changes since timestamp")
    public ResponseEntity<List<SyncMetadata>> pullChanges(
            @RequestParam UUID userId,
            @RequestParam(required = false) LocalDateTime lastSyncTime) {
        return ResponseEntity.ok(syncService.getChangesSince(userId, lastSyncTime));
    }
}
