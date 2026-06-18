package com.cco.agent.domain.service;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.domain.model.AgentDecision;
import com.cco.agent.domain.model.DecisionSource;
import com.cco.agent.domain.model.GroundingContext;
import com.cco.agent.domain.model.ProposedAction;
import com.cco.agent.domain.model.RiskSignal;
import com.cco.agent.domain.port.ReasoningPort;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
public class ReasoningOrchestrator {

    private final ReasoningPort reasoningPort;
    private final DeterministicRules deterministicRules;
    private final AgentProperties properties;

    public ReasoningOrchestrator(ReasoningPort reasoningPort, DeterministicRules deterministicRules, AgentProperties properties) {
        this.reasoningPort = reasoningPort;
        this.deterministicRules = deterministicRules;
        this.properties = properties;
    }

    public AgentDecision decide(RiskSignal signal, GroundingContext groundingContext) {
        ReasoningPort.ReasoningResult reasoning;
        try {
            reasoning = reasoningPort.reason(signal, groundingContext);
        } catch (RuntimeException ex) {
            return deterministicRules.decide(signal, groundingContext);
        }
        if (reasoning == null || !reasoning.usable()
                || reasoning.confidence() < properties.getConfidenceThreshold()
                || blank(reasoning.proposedActionType())) {
            return deterministicRules.decide(signal, groundingContext);
        }
        return llmDecision(signal, reasoning);
    }

    private AgentDecision llmDecision(RiskSignal signal, ReasoningPort.ReasoningResult reasoning) {
        String actionType = reasoning.proposedActionType().trim().toUpperCase();
        Instant now = Instant.now();
        ProposedAction action = new ProposedAction(
                UUID.randomUUID().toString(),
                "agent:" + signal.transitionId() + ":" + actionType,
                signal.containerId(),
                null,
                actionType,
                properties.getDefaultCurrentPriority(),
                "EXPEDITE".equals(actionType) ? properties.getExpediteRequestedPriority() : null,
                null,
                reasoning.explanation(),
                now,
                Map.of(
                        "transitionId", signal.transitionId(),
                        "predictionId", signal.predictionId() == null ? "" : signal.predictionId(),
                        "decisionSource", DecisionSource.LLM.name()
                )
        );
        return new AgentDecision(
                UUID.randomUUID().toString(),
                signal.containerId(),
                AgentDecision.DecisionOutcome.PROPOSE,
                DecisionSource.LLM,
                reasoning.explanation(),
                reasoning.confidence(),
                Optional.of(action),
                List.of(),
                now
        );
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
