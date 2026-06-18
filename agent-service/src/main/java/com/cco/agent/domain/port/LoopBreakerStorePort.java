package com.cco.agent.domain.port;

import java.util.List;

public interface LoopBreakerStorePort {
    List<String> recentActions(String containerId, int limit);

    void recordAction(String containerId, String actionType, int maxHistory);
}
