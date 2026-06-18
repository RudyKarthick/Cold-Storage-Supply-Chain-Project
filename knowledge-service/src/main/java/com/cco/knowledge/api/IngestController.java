package com.cco.knowledge.api;

import com.cco.knowledge.api.dto.IngestRequest;
import com.cco.knowledge.domain.service.IngestionService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class IngestController {

    private final IngestionService ingestionService;

    public IngestController(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping("/ingest")
    public IngestionService.IngestResult ingest(@Valid @RequestBody IngestRequest request) {
        return ingestionService.ingest(request.sourceId(), request.type(), request.text());
    }
}
