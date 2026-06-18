package com.cco.ingestion.domain.model;

import java.time.Instant;

public record SequenceGap(
        String deviceId,
        long expectedSequenceNumber,
        long observedSequenceNumber,
        long missingCount,
        Instant detectedAt
) {}
