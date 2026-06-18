package com.cco.ingestion.persistence.valkey;

import com.cco.ingestion.config.IngestionProperties;
import com.cco.ingestion.domain.model.DeviceKey;
import com.cco.ingestion.domain.port.DeduplicationPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Sliding-window dedup using a Valkey SET with TTL (FR-ING-04, EC-AGT-02).
 */
@Component
public class DedupWindowAdapter implements DeduplicationPort {

    private final StringRedisTemplate redisTemplate;
    private final Duration window;

    public DedupWindowAdapter(StringRedisTemplate redisTemplate, IngestionProperties properties) {
        this.redisTemplate = redisTemplate;
        this.window = Duration.ofMinutes(Math.max(1, properties.getDedupWindowMinutes()));
    }

    @Override
    public boolean isDuplicate(DeviceKey key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(redisKey(key)));
    }

    @Override
    public void markSeen(DeviceKey key) {
        redisTemplate.opsForValue().set(redisKey(key), "1", window);
    }

    private String redisKey(DeviceKey key) {
        return "dedup:" + key.deviceId() + ":" + key.sequenceNumber();
    }
}
