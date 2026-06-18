package com.cco.agent.domain.service;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.domain.model.AgentDecision;
import com.cco.agent.domain.model.DecisionSource;
import com.cco.agent.domain.model.GroundingContext;
import com.cco.agent.domain.model.ProposedAction;
import com.cco.agent.domain.model.RiskSignal;
import com.cco.events.common.RiskLevel;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
public class DeterministicRules {

    private final AgentProperties properties;

    public DeterministicRules(AgentProperties properties) {
        this.properties = properties;
    }

    public AgentDecision decide(RiskSignal signal, GroundingContext groundingContext) {
        if (signal.to() == RiskLevel.CRITICAL && "RUL_BREACH".equals(signal.reason())) {
            return proposed(signal, "rules: critical RUL breach requires expedite");
        }
        if (signal.to() == RiskLevel.CRITICAL && "TELEMETRY_LOST".equals(signal.reason())) {
            return proposed(signal, "rules: telemetry lost requires expedite review");
        }
        return new AgentDecision(
                UUID.randomUUID().toString(),
                signal.containerId(),
                AgentDecision.DecisionOutcome.SUPPRESS,
                DecisionSource.RULES,
                "rules: no eligible safety action",
                1.0,
                Optional.empty(),
                List.of(),
                Instant.now()
        );
    }

    public AgentDecision proposed(RiskSignal signal, String reason) {
        Instant now = Instant.now();
        ProposedAction action = new ProposedAction(
                UUID.randomUUID().toString(),
                "agent:" + signal.transitionId() + ":EXPEDITE",
                signal.containerId(),
                null,
                "EXPEDITE",
                properties.getDefaultCurrentPriority(),
                properties.getExpediteRequestedPriority(),
                null,
                reason,
                now,
                Map.of(
                        "transitionId", signal.transitionId(),
                        "predictionId", signal.predictionId() == null ? "" : signal.predictionId(),
                        "decisionSource", DecisionSource.RULES.name()
                )
        );
        return new AgentDecision(
                UUID.randomUUID().toString(),
                signal.containerId(),
                AgentDecision.DecisionOutcome.PROPOSE,
                DecisionSource.RULES,
                reason,
                1.0,
                Optional.of(action),
                List.of(),
                now
        );
    }
}
