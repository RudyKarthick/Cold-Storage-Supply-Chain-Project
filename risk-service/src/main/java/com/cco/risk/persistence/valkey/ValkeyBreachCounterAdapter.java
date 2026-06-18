package com.cco.risk.persistence.valkey;

import com.cco.risk.domain.model.BreachCounters;
import com.cco.risk.domain.port.BreachCounterPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ValkeyBreachCounterAdapter implements BreachCounterPort {

    private final StringRedisTemplate redisTemplate;

    public ValkeyBreachCounterAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public BreachCounters findByContainerId(String containerId) {
        Map<Object, Object> values = redisTemplate.opsForHash().entries(key(containerId));
        if (values.isEmpty()) {
            return new BreachCounters();
        }
        return new BreachCounters(
                parse(values.get("warning")),
                parse(values.get("critical")),
                parse(values.get("recovery"))
        );
    }

    @Override
    public void save(String containerId, BreachCounters counters) {
        redisTemplate.opsForHash().put(key(containerId), "warning",
                Integer.toString(counters.warningBreachCount()));
        redisTemplate.opsForHash().put(key(containerId), "critical",
                Integer.toString(counters.criticalBreachCount()));
        redisTemplate.opsForHash().put(key(containerId), "recovery",
                Integer.toString(counters.recoveryCount()));
    }

    private int parse(Object value) {
        if (value == null) {
            return 0;
        }
        return Integer.parseInt(value.toString());
    }

    private String key(String containerId) {
        return "risk:counters:" + containerId;
    }
}
