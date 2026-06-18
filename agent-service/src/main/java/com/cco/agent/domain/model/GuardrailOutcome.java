package com.cco.agent.domain.model;

public record GuardrailOutcome(
        String guardrail,
        boolean allowed,
        String reason
) {
    public static GuardrailOutcome allowed(String guardrail, String reason) {
        return new GuardrailOutcome(guardrail, true, reason);
    }

    public static GuardrailOutcome blocked(String guardrail, String reason) {
        return new GuardrailOutcome(guardrail, false, reason);
    }
}
