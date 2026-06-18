package com.cco.tms.domain.port;

import com.cco.tms.domain.model.TmsWebhookEvent;

public interface WebhookEventStorePort {
    TmsWebhookEvent save(TmsWebhookEvent event);
}
