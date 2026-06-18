package com.cco.risk.domain.port;

public interface IdempotencyPort {
    boolean seen(String predictionId);

    void markSeen(String predictionId);
}
