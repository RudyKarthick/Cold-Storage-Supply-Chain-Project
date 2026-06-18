package com.cco.risk.persistence.postgres;

import com.cco.risk.domain.model.RiskLevel;
import com.cco.risk.domain.model.TransitionReason;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "risk_transitions")
public class RiskTransitionEntity {

    @Id
    private String transitionId;

    private String containerId;

    @Enumerated(EnumType.STRING)
    private RiskLevel fromLevel;

    @Enumerated(EnumType.STRING)
    private RiskLevel toLevel;

    @Enumerated(EnumType.STRING)
    private TransitionReason reason;

    private Instant occurredAt;
    private String predictionId;

    protected RiskTransitionEntity() {
    }

    public RiskTransitionEntity(String transitionId,
                                String containerId,
                                RiskLevel fromLevel,
                                RiskLevel toLevel,
                                TransitionReason reason,
                                Instant occurredAt,
                                String predictionId) {
        this.transitionId = transitionId;
        this.containerId = containerId;
        this.fromLevel = fromLevel;
        this.toLevel = toLevel;
        this.reason = reason;
        this.occurredAt = occurredAt;
        this.predictionId = predictionId;
    }
}
