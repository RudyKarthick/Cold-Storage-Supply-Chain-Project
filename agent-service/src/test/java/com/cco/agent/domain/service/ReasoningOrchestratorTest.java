package com.cco.agent.domain.service;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.domain.model.AgentDecision;
import com.cco.agent.domain.model.DecisionSource;
import com.cco.agent.domain.model.GroundingContext;
import com.cco.agent.domain.port.ReasoningPort;
import com.cco.agent.support.FakeReasoningModel;
import com.cco.agent.support.fixtures.AgentFixtures;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReasoningOrchestratorTest {

    @Test
    void healthyLlmResultIsUsed() {
        FakeReasoningModel llm = new FakeReasoningModel();
        ReasoningOrchestrator orchestrator = orchestrator(llm);

        AgentDecision decision = orchestrator.decide(AgentFixtures.criticalRiskSignal(), new GroundingContext(List.of()));

        assertThat(decision.source()).isEqualTo(DecisionSource.LLM);
        assertThat(decision.proposedAction()).isPresent();
        assertThat(decision.proposedAction().orElseThrow().actionType()).isEqualTo("EXPEDITE");
    }

    @Test
    void fallsBackToRulesWhenLlmIsDown() {
        FakeReasoningModel llm = new FakeReasoningModel();
        llm.throwsFailure(new IllegalStateException("ollama unavailable"));
        ReasoningOrchestrator orchestrator = orchestrator(llm);

        AgentDecision decision = orchestrator.decide(AgentFixtures.criticalRiskSignal(), new GroundingContext(List.of()));

        assertThat(decision.source()).isEqualTo(DecisionSource.RULES);
        assertThat(decision.outcome()).isEqualTo(AgentDecision.DecisionOutcome.PROPOSE);
    }

    @Test
    void fallsBackToRulesWhenLlmConfidenceIsLow() {
        FakeReasoningModel llm = new FakeReasoningModel();
        llm.returns(new ReasoningPort.ReasoningResult(true, 0.20, "maybe expedite", "EXPEDITE"));
        ReasoningOrchestrator orchestrator = orchestrator(llm);

        AgentDecision decision = orchestrator.decide(AgentFixtures.criticalRiskSignal(), new GroundingContext(List.of()));

        assertThat(decision.source()).isEqualTo(DecisionSource.RULES);
        assertThat(decision.outcome()).isEqualTo(AgentDecision.DecisionOutcome.PROPOSE);
    }

    private ReasoningOrchestrator orchestrator(FakeReasoningModel llm) {
        AgentProperties properties = new AgentProperties();
        return new ReasoningOrchestrator(llm, new DeterministicRules(properties), properties);
    }
}
