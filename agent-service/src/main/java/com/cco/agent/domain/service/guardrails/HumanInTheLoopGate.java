package com.cco.agent.domain.service.guardrails;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.domain.model.CargoSensitivity;
import com.cco.agent.domain.model.GuardrailOutcome;
import org.springframework.stereotype.Component;

@Component
public class HumanInTheLoopGate {

    private final AgentProperties properties;

    public HumanInTheLoopGate(AgentProperties properties) {
        this.properties = properties;
    }

    public GuardrailOutcome evaluate(CargoSensitivity sensitivity, double confidence) {
        if (sensitivity == CargoSensitivity.PHARMA) {
            return GuardrailOutcome.blocked("HumanInTheLoopGate", "HUMAN_APPROVAL_REQUIRED_PHARMA");
        }
        return confidence >= properties.getConfidenceThreshold()
                ? GuardrailOutcome.allowed("HumanInTheLoopGate", "confidence above auto-propose threshold")
                : GuardrailOutcome.blocked("HumanInTheLoopGate", "HUMAN_APPROVAL_REQUIRED_LOW_CONFIDENCE");
    }
}
