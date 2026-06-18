package com.cco.risk.persistence.valkey;

import com.cco.risk.domain.port.IdempotencyPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class ValkeyIdempotencyAdapter implements IdempotencyPort {

    private static final Duration TTL = Duration.ofDays(7);

    private final StringRedisTemplate redisTemplate;

    public ValkeyIdempotencyAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean seen(String predictionId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key(predictionId)));
    }

    @Override
    public void markSeen(String predictionId) {
        redisTemplate.opsForValue().set(key(predictionId), "1", TTL);
    }

    private String key(String predictionId) {
        return "risk:idempotency:" + predictionId;
    }
}
