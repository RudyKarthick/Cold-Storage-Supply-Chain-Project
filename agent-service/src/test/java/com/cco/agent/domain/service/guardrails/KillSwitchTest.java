package com.cco.agent.domain.service.guardrails;

import com.cco.agent.support.InMemoryPorts;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KillSwitchTest {

    @Test
    void disabledAgentSuppressesAllProposals() {
        KillSwitch killSwitch = new KillSwitch(new InMemoryPorts.Switch(false));

        var outcome = killSwitch.evaluate();

        assertThat(outcome.allowed()).isFalse();
        assertThat(outcome.reason()).isEqualTo("KILL_SWITCH_OFF");
    }
}
