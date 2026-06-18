package com.cco.agent.persistence.valkey;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.domain.port.KillSwitchPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
public class ValkeyKillSwitchAdapter implements KillSwitchPort {

    private static final String KEY = "agent:kill-switch:enabled";

    private final AgentProperties properties;
    private final StringRedisTemplate redisTemplate;

    public ValkeyKillSwitchAdapter(AgentProperties properties, StringRedisTemplate redisTemplate) {
        this.properties = properties;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean enabled() {
        String value = redisTemplate.opsForValue().get(KEY);
        return value == null ? properties.isEnabled() : Boolean.parseBoolean(value);
    }

    @Override
    public void setEnabled(boolean enabled) {
        redisTemplate.opsForValue().set(KEY, Boolean.toString(enabled));
    }
}
