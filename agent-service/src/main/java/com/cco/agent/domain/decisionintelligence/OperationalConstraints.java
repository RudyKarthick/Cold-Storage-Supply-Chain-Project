package com.cco.agent.domain.decisionintelligence;

public record OperationalConstraints(
        boolean refrigerationCapacityAvailable,
        boolean operatorCapacityAvailable,
        boolean laneDisruption,
        int missingEvidenceCount
) {
    public OperationalConstraints {
        if (missingEvidenceCount < 0) {
            throw new IllegalArgumentException("missingEvidenceCount must be non-negative");
        }
    }
}
