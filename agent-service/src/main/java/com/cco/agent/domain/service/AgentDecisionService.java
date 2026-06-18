package com.cco.agent.domain.service;

import com.cco.agent.domain.model.AgentDecision;
import com.cco.agent.domain.model.CargoSensitivity;
import com.cco.agent.domain.model.DecisionSource;
import com.cco.agent.domain.model.GroundingContext;
import com.cco.agent.domain.model.GuardrailOutcome;
import com.cco.agent.domain.model.RiskSignal;
import com.cco.agent.domain.port.ActionProposalPublisher;
import com.cco.agent.domain.port.DecisionLedgerPort;
import com.cco.agent.domain.port.DecisionLogPublisher;
import com.cco.agent.domain.port.GroundingPort;
import com.cco.agent.domain.port.HumanApprovalPort;
import com.cco.agent.domain.service.guardrails.HumanInTheLoopGate;
import com.cco.agent.domain.service.guardrails.KillSwitch;
import com.cco.agent.domain.service.guardrails.LoopBreaker;
import com.cco.agent.domain.service.guardrails.PromptInjectionGuard;
import com.cco.agent.domain.service.guardrails.ToolAllowList;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AgentDecisionService {

    private final KillSwitch killSwitch;
    private final PromptInjectionGuard promptInjectionGuard;
    private final GroundingPort groundingPort;
    private final ReasoningOrchestrator reasoningOrchestrator;
    private final HumanInTheLoopGate humanInTheLoopGate;
    private final ToolAllowList toolAllowList;
    private final LoopBreaker loopBreaker;
    private final ActionProposalPublisher actionProposalPublisher;
    private final DecisionLogPublisher decisionLogPublisher;
    private final DecisionLedgerPort decisionLedgerPort;
    private final HumanApprovalPort humanApprovalPort;

    public AgentDecisionService(KillSwitch killSwitch,
                                PromptInjectionGuard promptInjectionGuard,
                                GroundingPort groundingPort,
                                ReasoningOrchestrator reasoningOrchestrator,
                                HumanInTheLoopGate humanInTheLoopGate,
                                ToolAllowList toolAllowList,
                                LoopBreaker loopBreaker,
                                ActionProposalPublisher actionProposalPublisher,
                                DecisionLogPublisher decisionLogPublisher,
                                DecisionLedgerPort decisionLedgerPort,
                                HumanApprovalPort humanApprovalPort) {
        this.killSwitch = killSwitch;
        this.promptInjectionGuard = promptInjectionGuard;
        this.groundingPort = groundingPort;
        this.reasoningOrchestrator = reasoningOrchestrator;
        this.humanInTheLoopGate = humanInTheLoopGate;
        this.toolAllowList = toolAllowList;
        this.loopBreaker = loopBreaker;
        this.actionProposalPublisher = actionProposalPublisher;
        this.decisionLogPublisher = decisionLogPublisher;
        this.decisionLedgerPort = decisionLedgerPort;
        this.humanApprovalPort = humanApprovalPort;
    }

    public AgentDecision decide(RiskSignal riskSignal) {
        List<GuardrailOutcome> guardrails = new ArrayList<>();

        GuardrailOutcome killSwitchOutcome = killSwitch.evaluate();
        guardrails.add(killSwitchOutcome);
        if (!killSwitchOutcome.allowed()) {
            return finalizeDecision(suppressed(riskSignal, "KILL_SWITCH_OFF", guardrails, DecisionSource.RULES));
        }

        String wrappedRisk = promptInjectionGuard.wrapUntrusted("risk-signal", riskSignal.asUntrustedText());
        guardrails.add(GuardrailOutcome.allowed("PromptInjectionGuard",
                "risk signal wrapped as untrusted data: " + wrappedRisk.substring(0, Math.min(60, wrappedRisk.length()))));

        GroundingContext grounding = promptInjectionGuard.wrapGrounding(groundingPort.retrieve(riskSignal));
        AgentDecision decision = reasoningOrchestrator.decide(riskSignal, grounding);
        guardrails.addAll(decision.guardrails());

        if (decision.outcome() != AgentDecision.DecisionOutcome.PROPOSE) {
            return finalizeDecision(withGuardrails(decision, guardrails));
        }

        CargoSensitivity sensitivity = CargoSensitivity.from(grounding);
        GuardrailOutcome hitlOutcome = humanInTheLoopGate.evaluate(sensitivity, decision.confidence());
        guardrails.add(hitlOutcome);
        if (!hitlOutcome.allowed()) {
            return finalizeDecision(deferred(riskSignal, decision, hitlOutcome.reason(), guardrails));
        }

        String actionType = decision.proposedAction().orElseThrow().actionType();
        GuardrailOutcome allowListOutcome = toolAllowList.evaluate(actionType);
        guardrails.add(allowListOutcome);
        if (!allowListOutcome.allowed()) {
            return finalizeDecision(suppressed(riskSignal, allowListOutcome.reason(), guardrails, decision.source()));
        }

        GuardrailOutcome loopOutcome = loopBreaker.evaluate(riskSignal.containerId(), actionType);
        guardrails.add(loopOutcome);
        if (!loopOutcome.allowed()) {
            return finalizeDecision(suppressed(riskSignal, loopOutcome.reason(), guardrails, decision.source()));
        }

        return finalizeDecision(withGuardrails(decision, guardrails));
    }

    private AgentDecision finalizeDecision(AgentDecision decision) {
        AgentDecision saved = decisionLedgerPort.save(decision);
        if (saved.outcome() == AgentDecision.DecisionOutcome.PROPOSE) {
            saved.proposedAction().ifPresent(actionProposalPublisher::publish);
        } else if (saved.outcome() == AgentDecision.DecisionOutcome.DEFER_TO_HUMAN) {
            humanApprovalPort.raiseApprovalRequest(saved);
        }
        decisionLogPublisher.publish(saved);
        return saved;
    }

    private AgentDecision suppressed(RiskSignal riskSignal,
                                     String reason,
                                     List<GuardrailOutcome> guardrails,
                                     DecisionSource source) {
        return new AgentDecision(
                UUID.randomUUID().toString(),
                riskSignal.containerId(),
                AgentDecision.DecisionOutcome.SUPPRESS,
                source,
                reason,
                1.0,
                Optional.empty(),
                List.copyOf(guardrails),
                Instant.now()
        );
    }

    private AgentDecision deferred(RiskSignal riskSignal,
                                   AgentDecision original,
                                   String reason,
                                   List<GuardrailOutcome> guardrails) {
        return new AgentDecision(
                UUID.randomUUID().toString(),
                riskSignal.containerId(),
                AgentDecision.DecisionOutcome.DEFER_TO_HUMAN,
                original.source(),
                reason,
                original.confidence(),
                original.proposedAction(),
                List.copyOf(guardrails),
                Instant.now()
        );
    }

    private AgentDecision withGuardrails(AgentDecision decision, List<GuardrailOutcome> guardrails) {
        return new AgentDecision(
                decision.decisionId(),
                decision.containerId(),
                decision.outcome(),
                decision.source(),
                decision.reason(),
                decision.confidence(),
                decision.proposedAction(),
                List.copyOf(guardrails),
                decision.decidedAt()
        );
    }
}
