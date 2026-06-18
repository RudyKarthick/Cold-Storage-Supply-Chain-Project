package com.cco.agent.domain.service;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.domain.model.AgentDecision;
import com.cco.agent.domain.model.DecisionSource;
import com.cco.agent.domain.model.GroundingContext;
import com.cco.agent.support.fixtures.AgentFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DeterministicRulesTest {

    private final DeterministicRules rules = new DeterministicRules(new AgentProperties());

    @Test
    void proposesSafeFallbackWhenCriticalRulBreachArrives() {
        AgentDecision decision = rules.decide(AgentFixtures.criticalRiskSignal(), new GroundingContext(List.of()));

        assertThat(decision.outcome()).isEqualTo(AgentDecision.DecisionOutcome.PROPOSE);
        assertThat(decision.source()).isEqualTo(DecisionSource.RULES);
        assertThat(decision.proposedAction()).isPresent();
        assertThat(decision.proposedAction().orElseThrow().actionType()).isEqualTo("EXPEDITE");
    }

    @Test
    void suppressesNonCriticalSignal() {
        AgentDecision decision = rules.decide(
                AgentFixtures.warningRiskSignal("warning-container"),
                new GroundingContext(List.of()));

        assertThat(decision.outcome()).isEqualTo(AgentDecision.DecisionOutcome.SUPPRESS);
        assertThat(decision.proposedAction()).isEmpty();
    }
}
