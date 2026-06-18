package com.cco.ingestion.api.dto;

import java.time.Instant;

public record ReplayRequest(
        String deviceId,
        Instant from,
        Instant to
) {}
