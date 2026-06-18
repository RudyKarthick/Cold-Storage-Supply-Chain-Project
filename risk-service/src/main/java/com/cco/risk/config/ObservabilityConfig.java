package com.cco.risk.config;

import com.cco.risk.domain.service.RiskEvaluator;
import com.cco.risk.domain.service.TelemetryLostHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ObservabilityConfig {

    @Bean
    public RiskEvaluator riskEvaluator() {
        return new RiskEvaluator();
    }

    @Bean
    public TelemetryLostHandler telemetryLostHandler() {
        return new TelemetryLostHandler();
    }
}
