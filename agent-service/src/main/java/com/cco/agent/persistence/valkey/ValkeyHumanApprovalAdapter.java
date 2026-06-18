package com.cco.agent.persistence.valkey;

import com.cco.agent.domain.model.AgentDecision;
import com.cco.agent.domain.port.HumanApprovalPort;
import com.cco.events.serde.CcoObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ValkeyHumanApprovalAdapter implements HumanApprovalPort {

    private static final String KEY = "agent:hitl:pending";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper = CcoObjectMapper.create();

    public ValkeyHumanApprovalAdapter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public void raiseApprovalRequest(AgentDecision decision) {
        try {
            redisTemplate.opsForList().rightPush(KEY, objectMapper.writeValueAsString(decision));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("failed to serialize approval request " + decision.decisionId(), ex);
        }
    }

    @Override
    public List<AgentDecision> pendingApprovals() {
        List<String> raw = redisTemplate.opsForList().range(KEY, 0, -1);
        if (raw == null) {
            return List.of();
        }
        return raw.stream().map(this::readDecision).toList();
    }

    @Override
    public boolean approve(String decisionId) {
        return removePending(decisionId);
    }

    @Override
    public boolean reject(String decisionId) {
        return removePending(decisionId);
    }

    private boolean removePending(String decisionId) {
        List<String> raw = redisTemplate.opsForList().range(KEY, 0, -1);
        if (raw == null) {
            return false;
        }
        for (String value : raw) {
            AgentDecision decision = readDecision(value);
            if (decision.decisionId().equals(decisionId)) {
                Long removed = redisTemplate.opsForList().remove(KEY, 1, value);
                return removed != null && removed > 0;
            }
        }
        return false;
    }

    private AgentDecision readDecision(String value) {
        try {
            return objectMapper.readValue(value, AgentDecision.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("failed to deserialize approval request", ex);
        }
    }
}
