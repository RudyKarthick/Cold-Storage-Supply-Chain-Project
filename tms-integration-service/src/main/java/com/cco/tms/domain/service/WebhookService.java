package com.cco.tms.domain.service;

import com.cco.tms.domain.model.TmsWebhookEvent;
import com.cco.tms.domain.port.WebhookEventStorePort;
import com.cco.tms.domain.port.WebhookPublisher;
import org.springframework.stereotype.Service;

@Service
public class WebhookService {

    private final WebhookEventStorePort store;
    private final WebhookPublisher publisher;

    public WebhookService(WebhookEventStorePort store, WebhookPublisher publisher) {
        this.store = store;
        this.publisher = publisher;
    }

    public TmsWebhookEvent ingest(TmsWebhookEvent event) {
        validate(event);
        TmsWebhookEvent saved = store.save(event);
        publisher.publish(saved);
        return saved;
    }

    private void validate(TmsWebhookEvent event) {
        if (blank(event.webhookId()) || blank(event.containerId()) || blank(event.eventType())) {
            throw new IllegalArgumentException("webhookId, containerId, and eventType are required");
        }
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
