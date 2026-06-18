package com.cco.agent.config;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ObservabilityConfig {

    public ObservabilityConfig(MeterRegistry meterRegistry) {
        meterRegistry.config().commonTags("service", "agent-service");
    }
}
