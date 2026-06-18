package com.cco.agent.persistence.postgres;

import com.cco.agent.domain.model.AgentDecision;
import com.cco.agent.domain.port.DecisionLedgerPort;
import com.cco.events.serde.CcoObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class PostgresDecisionLedger implements DecisionLedgerPort {

    private final DecisionLedgerRepository repository;
    private final ObjectMapper objectMapper = CcoObjectMapper.create();

    public PostgresDecisionLedger(DecisionLedgerRepository repository) {
        this.repository = repository;
    }

    @Override
    public AgentDecision save(AgentDecision decision) {
        repository.save(new DecisionLedgerEntity(
                decision.decisionId(),
                decision.containerId(),
                decision.outcome().name(),
                decision.reason(),
                decision.source().name(),
                decision.confidence(),
                writeNullable(decision.proposedAction().orElse(null)),
                writeNullable(decision.guardrails()),
                decision.decidedAt()
        ));
        return decision;
    }

    private String writeNullable(Object value) {
        try {
            return value == null ? null : objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("failed to serialize decision ledger details", ex);
        }
    }
}
