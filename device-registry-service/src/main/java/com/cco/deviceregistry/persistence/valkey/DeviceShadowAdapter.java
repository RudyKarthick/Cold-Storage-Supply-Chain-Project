package com.cco.deviceregistry.persistence.valkey;

import com.cco.deviceregistry.config.DeviceRegistryProperties;
import com.cco.deviceregistry.domain.model.DeviceShadow;
import com.cco.deviceregistry.domain.port.DeviceShadowPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Component
public class DeviceShadowAdapter implements DeviceShadowPort {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final Duration ttl;

    public DeviceShadowAdapter(StringRedisTemplate redisTemplate,
                               ObjectMapper objectMapper,
                               DeviceRegistryProperties properties) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.ttl = Duration.ofDays(Math.max(1, properties.getShadowTtlDays()));
    }

    @Override
    public Optional<DeviceShadow> findByDeviceId(String deviceId) {
        String json = redisTemplate.opsForValue().get(key(deviceId));
        if (json == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(json, DeviceShadow.class));
        } catch (Exception e) {
            throw new RuntimeException("Failed to read device shadow for " + deviceId, e);
        }
    }

    @Override
    public List<DeviceShadow> findAll() {
        var ids = redisTemplate.opsForSet().members(indexKey());
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return ids.stream()
                .map(this::findByDeviceId)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public void save(DeviceShadow shadow) {
        try {
            redisTemplate.opsForValue().set(key(shadow.deviceId()), objectMapper.writeValueAsString(shadow), ttl);
            redisTemplate.opsForSet().add(indexKey(), shadow.deviceId());
        } catch (Exception e) {
            throw new RuntimeException("Failed to write device shadow for " + shadow.deviceId(), e);
        }
    }

    private String key(String deviceId) {
        return "device-shadow:" + deviceId;
    }

    private String indexKey() {
        return "device-shadow:index";
    }
}
