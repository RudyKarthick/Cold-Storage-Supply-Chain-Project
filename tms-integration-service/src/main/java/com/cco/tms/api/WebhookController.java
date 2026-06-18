package com.cco.tms.api;

import com.cco.tms.api.dto.TmsWebhookRequest;
import com.cco.tms.domain.model.TmsWebhookEvent;
import com.cco.tms.domain.service.WebhookService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/tms")
public class WebhookController {

    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/webhook")
    public ResponseEntity<TmsWebhookEvent> ingest(@Valid @RequestBody TmsWebhookRequest request) {
        TmsWebhookEvent event = new TmsWebhookEvent(
                request.webhookId(),
                request.containerId(),
                request.carrierId(),
                request.eventType(),
                request.payload(),
                Instant.now()
        );
        return ResponseEntity.accepted().body(webhookService.ingest(event));
    }
}
