package com.cco.mqttbridge.valkey;

import com.cco.mqttbridge.config.BridgeProperties;
import com.cco.mqttbridge.domain.model.RawMqttMessage;
import com.cco.mqttbridge.domain.port.DedupPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class ValkeyDedupAdapter implements DedupPort {

    private final StringRedisTemplate redisTemplate;
    private final BridgeProperties properties;

    public ValkeyDedupAdapter(StringRedisTemplate redisTemplate, BridgeProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    @Override
    public boolean markIfNew(RawMqttMessage message) {
        Boolean inserted = redisTemplate.opsForValue()
                .setIfAbsent(dedupKey(message), "1", properties.getDedupTtl());
        return Boolean.TRUE.equals(inserted);
    }

    private String dedupKey(RawMqttMessage message) {
        return "mqttbridge:dedup:%s:%d".formatted(message.deviceId(), message.mqttMessageId());
    }
}
