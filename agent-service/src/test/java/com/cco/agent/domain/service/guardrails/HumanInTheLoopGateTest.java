package com.cco.agent.domain.service.guardrails;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.domain.model.CargoSensitivity;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HumanInTheLoopGateTest {

    private final HumanInTheLoopGate gate = new HumanInTheLoopGate(new AgentProperties());

    @Test
    void pharmaRequiresHumanApproval() {
        var outcome = gate.evaluate(CargoSensitivity.PHARMA, 0.99);

        assertThat(outcome.allowed()).isFalse();
        assertThat(outcome.reason()).isEqualTo("HUMAN_APPROVAL_REQUIRED_PHARMA");
    }

    @Test
    void perishableHighConfidenceMayAutoPropose() {
        assertThat(gate.evaluate(CargoSensitivity.PERISHABLE, 0.80).allowed()).isTrue();
    }

    @Test
    void lowConfidenceRequiresHumanApproval() {
        var outcome = gate.evaluate(CargoSensitivity.PERISHABLE, 0.79);

        assertThat(outcome.allowed()).isFalse();
        assertThat(outcome.reason()).isEqualTo("HUMAN_APPROVAL_REQUIRED_LOW_CONFIDENCE");
    }
}
