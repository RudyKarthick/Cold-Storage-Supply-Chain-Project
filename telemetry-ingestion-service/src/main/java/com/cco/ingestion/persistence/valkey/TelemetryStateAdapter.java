package com.cco.ingestion.persistence.valkey;

import com.cco.ingestion.config.IngestionProperties;
import com.cco.ingestion.domain.model.TelemetryState;
import com.cco.ingestion.domain.port.TelemetryStatePort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

@Component
public class TelemetryStateAdapter implements TelemetryStatePort {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration ttl;

    public TelemetryStateAdapter(StringRedisTemplate redisTemplate,
                                 ObjectMapper objectMapper,
                                 IngestionProperties properties) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.ttl = Duration.ofMinutes(Math.max(1, properties.getDedupWindowMinutes()));
    }

    @Override
    public Optional<TelemetryState> findByDeviceAndContainer(String deviceId, String containerId) {
        String json = redisTemplate.opsForValue().get(stateKey(deviceId, containerId));
        if (json == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(json, TelemetryState.class));
        } catch (Exception e) {
            throw new RuntimeException("Failed to read telemetry state for " + deviceId, e);
        }
    }

    @Override
    public void save(String deviceId, String containerId, TelemetryState state) {
        try {
            redisTemplate.opsForValue().set(stateKey(deviceId, containerId), objectMapper.writeValueAsString(state), ttl);
        } catch (Exception e) {
            throw new RuntimeException("Failed to write telemetry state for " + deviceId, e);
        }
    }

    private String stateKey(String deviceId, String containerId) {
        return "telemetry-state:" + deviceId + ":" + containerId;
    }
}
