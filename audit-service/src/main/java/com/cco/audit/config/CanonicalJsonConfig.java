package com.cco.audit.config;

import com.cco.audit.domain.service.HashChain;
import com.cco.events.serde.CcoObjectMapper;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class CanonicalJsonConfig {

    @Bean
    @Primary
    public ObjectMapper canonicalObjectMapper() {
        return CcoObjectMapper.create()
                .configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true)
                .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
    }

    @Bean
    public HashChain hashChain() {
        return new HashChain();
    }
}
