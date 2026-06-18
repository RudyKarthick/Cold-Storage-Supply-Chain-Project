package com.cco.ingestion.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Apicurio Registry wiring for Avro serdes (DR-SCHEMA-01).
 * Actual serde beans live in KafkaConfig; this holds registry-specific properties.
 */
@Configuration
public class SchemaRegistryConfig {

    @Value("${cco.schema-registry.url}")
    private String registryUrl;

    public String getRegistryUrl() {
        return registryUrl;
    }
}
