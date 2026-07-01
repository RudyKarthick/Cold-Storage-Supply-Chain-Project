package com.cco.ontology.api.dto;

import com.cco.ontology.domain.model.CustomerPriority;

public record CustomerPriorityView(String customerId, CustomerPriority priority) {
}
