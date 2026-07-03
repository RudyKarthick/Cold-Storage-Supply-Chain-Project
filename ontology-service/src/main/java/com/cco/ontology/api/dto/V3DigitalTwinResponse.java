package com.cco.ontology.api.dto;

import java.util.Map;

public record V3DigitalTwinResponse(
        V3DigitalTwinResponseMetadata metadata,
        Map<String, Object> data
) {
}
