package com.cco.agent.persistence.valkey;

import com.cco.agent.domain.port.LoopBreakerStorePort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ValkeyLoopBreakerStore implements LoopBreakerStorePort {

    private final StringRedisTemplate redisTemplate;

    public ValkeyLoopBreakerStore(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public List<String> recentActions(String containerId, int limit) {
        return redisTemplate.opsForList().range(key(containerId), 0, Math.max(0, limit - 1));
    }

    @Override
    public void recordAction(String containerId, String actionType, int maxHistory) {
        String key = key(containerId);
        redisTemplate.opsForList().leftPush(key, actionType);
        redisTemplate.opsForList().trim(key, 0, Math.max(0, maxHistory - 1));
    }

    private String key(String containerId) {
        return "agent:loop:" + containerId;
    }
}
