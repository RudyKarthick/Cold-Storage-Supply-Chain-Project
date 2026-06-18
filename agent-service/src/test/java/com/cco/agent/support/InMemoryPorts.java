package com.cco.agent.support;

import com.cco.agent.domain.model.AgentDecision;
import com.cco.agent.domain.model.ProposedAction;
import com.cco.agent.domain.port.ActionProposalPublisher;
import com.cco.agent.domain.port.DecisionLedgerPort;
import com.cco.agent.domain.port.DecisionLogPublisher;
import com.cco.agent.domain.port.HumanApprovalPort;
import com.cco.agent.domain.port.KillSwitchPort;
import com.cco.agent.domain.port.LoopBreakerStorePort;
import com.cco.agent.domain.port.RateLimiterPort;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

public final class InMemoryPorts {

    private InMemoryPorts() {
    }

    public static class Switch implements KillSwitchPort {
        private boolean enabled;

        public Switch(boolean enabled) {
            this.enabled = enabled;
        }

        @Override
        public boolean enabled() {
            return enabled;
        }

        @Override
        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class Proposals implements ActionProposalPublisher {
        public final List<ProposedAction> published = new ArrayList<>();

        @Override
        public void publish(ProposedAction proposedAction) {
            published.add(proposedAction);
        }
    }

    public static class Decisions implements DecisionLogPublisher, DecisionLedgerPort {
        public final List<AgentDecision> logged = new ArrayList<>();
        public final List<AgentDecision> saved = new ArrayList<>();

        @Override
        public void publish(AgentDecision decision) {
            logged.add(decision);
        }

        @Override
        public AgentDecision save(AgentDecision decision) {
            saved.add(decision);
            return decision;
        }
    }

    public static class Approvals implements HumanApprovalPort {
        public final List<AgentDecision> pending = new ArrayList<>();

        @Override
        public void raiseApprovalRequest(AgentDecision decision) {
            pending.add(decision);
        }

        @Override
        public List<AgentDecision> pendingApprovals() {
            return List.copyOf(pending);
        }

        @Override
        public boolean approve(String decisionId) {
            return pending.removeIf(decision -> decision.decisionId().equals(decisionId));
        }

        @Override
        public boolean reject(String decisionId) {
            return pending.removeIf(decision -> decision.decisionId().equals(decisionId));
        }
    }

    public static class RateLimiter implements RateLimiterPort {
        private final Map<String, Integer> counts = new HashMap<>();

        @Override
        public boolean tryAcquire(String containerId, Duration window, int maxPermits) {
            int count = counts.merge(containerId, 1, Integer::sum);
            return count <= maxPermits;
        }
    }

    public static class LoopStore implements LoopBreakerStorePort {
        private final Map<String, LinkedList<String>> actions = new HashMap<>();

        @Override
        public List<String> recentActions(String containerId, int limit) {
            return actions.getOrDefault(containerId, new LinkedList<>()).stream().limit(limit).toList();
        }

        @Override
        public void recordAction(String containerId, String actionType, int maxHistory) {
            LinkedList<String> history = actions.computeIfAbsent(containerId, ignored -> new LinkedList<>());
            history.addFirst(actionType);
            while (history.size() > maxHistory) {
                history.removeLast();
            }
        }
    }
}
