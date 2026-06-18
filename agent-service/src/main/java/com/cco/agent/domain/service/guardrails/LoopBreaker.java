package com.cco.agent.domain.service.guardrails;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.domain.model.GuardrailOutcome;
import com.cco.agent.domain.port.LoopBreakerStorePort;
import com.cco.agent.domain.port.RateLimiterPort;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LoopBreaker {

    private final RateLimiterPort rateLimiterPort;
    private final LoopBreakerStorePort loopBreakerStorePort;
    private final AgentProperties properties;

    public LoopBreaker(RateLimiterPort rateLimiterPort,
                       LoopBreakerStorePort loopBreakerStorePort,
                       AgentProperties properties) {
        this.rateLimiterPort = rateLimiterPort;
        this.loopBreakerStorePort = loopBreakerStorePort;
        this.properties = properties;
    }

    public GuardrailOutcome evaluate(String containerId, String proposedActionType) {
        if (!rateLimiterPort.tryAcquire(
                containerId,
                properties.getRateLimitWindow(),
                properties.getProposalsPerContainerWindow())) {
            return GuardrailOutcome.blocked("LoopBreaker", "RATE_LIMIT_EXCEEDED");
        }
        List<String> recent = loopBreakerStorePort.recentActions(containerId, properties.getLoopHistorySize());
        if (oscillates(recent, proposedActionType)) {
            return GuardrailOutcome.blocked("LoopBreaker", "LOOP_DETECTED");
        }
        loopBreakerStorePort.recordAction(containerId, proposedActionType, properties.getLoopHistorySize());
        return GuardrailOutcome.allowed("LoopBreaker", "proposal window and loop checks passed");
    }

    private boolean oscillates(List<String> recent, String proposedActionType) {
        if (recent == null || recent.size() < 2 || proposedActionType == null) {
            return false;
        }
        String previous = recent.get(0);
        String beforePrevious = recent.get(1);
        return proposedActionType.equals(beforePrevious) && !proposedActionType.equals(previous);
    }
}
