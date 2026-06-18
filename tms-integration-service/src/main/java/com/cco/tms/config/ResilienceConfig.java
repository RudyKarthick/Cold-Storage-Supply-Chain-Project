package com.cco.tms.config;

import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ResilienceConfig {

    @Bean
    public RetryRegistry retryRegistry(TmsProperties properties) {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(Math.max(1, properties.getTms().getRetryAttempts()))
                .waitDuration(properties.getTms().getRetryWait())
                .retryExceptions(RuntimeException.class)
                .build();
        return RetryRegistry.of(config);
    }
}
