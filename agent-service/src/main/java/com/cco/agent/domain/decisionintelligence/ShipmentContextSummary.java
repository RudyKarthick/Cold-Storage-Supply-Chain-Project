package com.cco.agent.domain.decisionintelligence;

public record ShipmentContextSummary(
        String shipmentId,
        String customerId,
        String slaPolicyId
) {
    public boolean hasShipmentLinkage() {
        return shipmentId != null && !shipmentId.isBlank();
    }
}
