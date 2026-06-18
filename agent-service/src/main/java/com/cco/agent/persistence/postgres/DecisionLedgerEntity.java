package com.cco.agent.persistence.postgres;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "decision_ledger")
public class DecisionLedgerEntity {

    @Id
    @Column(name = "decision_id", nullable = false)
    private String decisionId;

    @Column(name = "container_id", nullable = false)
    private String containerId;

    @Column(name = "outcome", nullable = false)
    private String outcome;

    @Column(name = "reason")
    private String reason;

    @Column(name = "source")
    private String source;

    @Column(name = "confidence", nullable = false)
    private double confidence;

    @Column(name = "proposed_action_json")
    private String proposedActionJson;

    @Column(name = "guardrails_json", nullable = false)
    private String guardrailsJson;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected DecisionLedgerEntity() {
    }

    public DecisionLedgerEntity(String decisionId,
                                String containerId,
                                String outcome,
                                String reason,
                                String source,
                                double confidence,
                                String proposedActionJson,
                                String guardrailsJson,
                                Instant createdAt) {
        this.decisionId = decisionId;
        this.containerId = containerId;
        this.outcome = outcome;
        this.reason = reason;
        this.source = source;
        this.confidence = confidence;
        this.proposedActionJson = proposedActionJson;
        this.guardrailsJson = guardrailsJson;
        this.createdAt = createdAt;
    }

    public String getDecisionId() {
        return decisionId;
    }

    public String getContainerId() {
        return containerId;
    }

    public String getOutcome() {
        return outcome;
    }

    public String getReason() {
        return reason;
    }

    public String getSource() {
        return source;
    }

    public double getConfidence() {
        return confidence;
    }

    public String getProposedActionJson() {
        return proposedActionJson;
    }

    public String getGuardrailsJson() {
        return guardrailsJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
