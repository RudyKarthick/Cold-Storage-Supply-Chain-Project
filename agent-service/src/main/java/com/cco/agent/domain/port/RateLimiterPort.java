package com.cco.agent.domain.port;

import java.time.Duration;

public interface RateLimiterPort {
    boolean tryAcquire(String containerId, Duration window, int maxPermits);
}
