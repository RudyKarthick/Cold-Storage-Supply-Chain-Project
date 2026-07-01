package com.cco.bff.api.dto;

import java.util.Map;

public record OntologyAnalyticsEnrichmentView(
        Map<String, Long> decisionsByCustomerPriority,
        Map<String, Long> decisionsBySlaPolicy,
        Map<String, Long> decisionsByTransportLane,
        Map<String, Long> decisionsByFacility,
        Map<String, Long> decisionsByWarehouse,
        String status,
        String limitation
) {
}
