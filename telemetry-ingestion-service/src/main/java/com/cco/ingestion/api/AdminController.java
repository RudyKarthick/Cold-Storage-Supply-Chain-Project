package com.cco.ingestion.api;

import com.cco.ingestion.api.dto.ReplayRequest;
import com.cco.ingestion.domain.service.IngestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
public class AdminController {

    private final IngestionService ingestionService;

    public AdminController(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    /**
     * Triggers a backfill replay for a device over a time window (FR-ING-06).
    * Backfill messages are tagged so stale alerts are suppressed (EC-AGT-06).
     */
    @PostMapping("/replay")
    public ResponseEntity<Void> triggerReplay(@RequestBody ReplayRequest request) {
        // Replay logic: re-enqueue stored raw readings from the given window.
        // Implementation wired once the replay use-case service is built.
        return ResponseEntity.accepted().build();
    }
}
