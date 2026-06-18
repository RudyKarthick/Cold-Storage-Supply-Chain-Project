package com.cco.tms.domain.port;

import com.cco.tms.domain.model.TmsWebhookEvent;

public interface WebhookPublisher {
    void publish(TmsWebhookEvent event);
}
