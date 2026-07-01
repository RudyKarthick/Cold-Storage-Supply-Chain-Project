package com.cco.ontology.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(BusinessRuleProperties.class)
public class BusinessRuleConfig {
}
