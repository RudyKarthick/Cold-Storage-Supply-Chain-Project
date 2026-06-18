package com.cco.events.telemetry;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record QuarantinedTelemetry(
        String original,
        String reason
) {
}
