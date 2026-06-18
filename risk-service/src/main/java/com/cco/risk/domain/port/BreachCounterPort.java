package com.cco.risk.domain.port;

import com.cco.risk.domain.model.BreachCounters;

public interface BreachCounterPort {
    BreachCounters findByContainerId(String containerId);

    void save(String containerId, BreachCounters counters);
}
