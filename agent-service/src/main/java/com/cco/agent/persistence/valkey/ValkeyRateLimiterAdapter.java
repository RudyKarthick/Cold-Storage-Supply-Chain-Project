package com.cco.agent.persistence.valkey;

import com.cco.agent.domain.port.RateLimiterPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class ValkeyRateLimiterAdapter implements RateLimiterPort {

    private final StringRedisTemplate redisTemplate;

    public ValkeyRateLimiterAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean tryAcquire(String containerId, Duration window, int maxPermits) {
        String key = "agent:rate:" + containerId;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, window);
        }
        return count != null && count <= maxPermits;
    }
}
