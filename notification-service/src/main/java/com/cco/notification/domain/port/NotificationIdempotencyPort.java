package com.cco.notification.domain.port;

public interface NotificationIdempotencyPort {
    boolean seen(String eventId);

    void markSeen(String eventId);
}
