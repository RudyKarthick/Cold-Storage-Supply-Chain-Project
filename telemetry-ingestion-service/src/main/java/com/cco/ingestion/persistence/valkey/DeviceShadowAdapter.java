package com.cco.ingestion.persistence.valkey;

import com.cco.ingestion.domain.model.CanonicalReading;
import com.cco.ingestion.domain.port.DeviceShadowPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Writes the last-known device state to Valkey for downstream liveness checks (FR-ING-08).
 */
@Component
public class DeviceShadowAdapter implements DeviceShadowPort {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public DeviceShadowAdapter(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public void updateShadow(CanonicalReading reading) {
        try {
            String json = objectMapper.writeValueAsString(reading);
            redisTemplate.opsForValue().set(shadowKey(reading.deviceId()), json);
        } catch (Exception e) {
            throw new RuntimeException("Failed to write device shadow for " + reading.deviceId(), e);
        }
    }

    private String shadowKey(String deviceId) {
        return "shadow:" + deviceId;
    }
}
