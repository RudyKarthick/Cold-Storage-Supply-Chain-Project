package com.cco.risk.persistence.postgres;

import com.cco.risk.domain.model.RiskLevel;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "risk_state")
public class RiskStateEntity {

    @Id
    private String containerId;

    @Enumerated(EnumType.STRING)
    private RiskLevel level;

    private String lastPredictionId;
    private Instant updatedAt;

    protected RiskStateEntity() {
    }

    public RiskStateEntity(String containerId,
                           RiskLevel level,
                           String lastPredictionId,
                           Instant updatedAt) {
        this.containerId = containerId;
        this.level = level;
        this.lastPredictionId = lastPredictionId;
        this.updatedAt = updatedAt;
    }

    public String getContainerId() {
        return containerId;
    }

    public RiskLevel getLevel() {
        return level;
    }

    public String getLastPredictionId() {
        return lastPredictionId;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
