package com.cco.agent.domain.service.guardrails;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.domain.model.GuardrailOutcome;
import org.springframework.stereotype.Component;

@Component
public class ToolAllowList {

    private final AgentProperties properties;

    public ToolAllowList(AgentProperties properties) {
        this.properties = properties;
    }

    public GuardrailOutcome evaluate(String actionType) {
        boolean allowed = properties.getAllowedActions().contains(actionType);
        return allowed
                ? GuardrailOutcome.allowed("ToolAllowList", "action allowlisted")
                : GuardrailOutcome.blocked("ToolAllowList", "ACTION_NOT_ALLOWLISTED");
    }
}
