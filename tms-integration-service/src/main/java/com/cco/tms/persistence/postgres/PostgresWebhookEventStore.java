package com.cco.tms.persistence.postgres;

import com.cco.tms.domain.model.TmsWebhookEvent;
import com.cco.tms.domain.port.WebhookEventStorePort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class PostgresWebhookEventStore implements WebhookEventStorePort {

    private final WebhookEventRepository repository;
    private final ObjectMapper objectMapper;

    public PostgresWebhookEventStore(WebhookEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Override
    public TmsWebhookEvent save(TmsWebhookEvent event) {
        return toDomain(repository.save(toEntity(event)));
    }

    private WebhookEventEntity toEntity(TmsWebhookEvent event) {
        try {
            return new WebhookEventEntity(
                    event.webhookId(),
                    event.containerId(),
                    event.carrierId(),
                    event.eventType(),
                    objectMapper.writeValueAsString(event.payload() == null ? Map.of() : event.payload()),
                    event.receivedAt()
            );
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("webhook payload is not JSON serializable", ex);
        }
    }

    @SuppressWarnings("unchecked")
    private TmsWebhookEvent toDomain(WebhookEventEntity entity) {
        try {
            return new TmsWebhookEvent(
                    entity.getWebhookId(),
                    entity.getContainerId(),
                    entity.getCarrierId(),
                    entity.getEventType(),
                    objectMapper.readValue(entity.getPayload(), Map.class),
                    entity.getReceivedAt()
            );
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("stored webhook payload is not JSON", ex);
        }
    }
}
