package com.cco.notification.persistence.valkey;

import com.cco.notification.config.NotificationProperties;
import com.cco.notification.domain.port.NotificationIdempotencyPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class ValkeyIdempotencyAdapter implements NotificationIdempotencyPort {

    private final StringRedisTemplate redisTemplate;
    private final NotificationProperties properties;

    public ValkeyIdempotencyAdapter(StringRedisTemplate redisTemplate,
                                    NotificationProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    @Override
    public boolean seen(String eventId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key(eventId)));
    }

    @Override
    public void markSeen(String eventId) {
        redisTemplate.opsForValue().set(key(eventId), "1", Duration.ofDays(properties.getIdempotencyTtlDays()));
    }

    private String key(String eventId) {
        return "notification:idempotency:" + eventId;
    }
}
