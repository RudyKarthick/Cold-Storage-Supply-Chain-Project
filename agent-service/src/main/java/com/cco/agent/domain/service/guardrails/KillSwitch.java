package com.cco.agent.domain.service.guardrails;

import com.cco.agent.domain.model.GuardrailOutcome;
import com.cco.agent.domain.port.KillSwitchPort;
import org.springframework.stereotype.Component;

@Component
public class KillSwitch {

    private final KillSwitchPort killSwitchPort;

    public KillSwitch(KillSwitchPort killSwitchPort) {
        this.killSwitchPort = killSwitchPort;
    }

    public boolean enabled() {
        return killSwitchPort.enabled();
    }

    public GuardrailOutcome evaluate() {
        return enabled()
                ? GuardrailOutcome.allowed("KillSwitch", "agent enabled")
                : GuardrailOutcome.blocked("KillSwitch", "KILL_SWITCH_OFF");
    }
}
