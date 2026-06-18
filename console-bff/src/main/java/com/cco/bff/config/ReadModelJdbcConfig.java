package com.cco.bff.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;

@Configuration
@ConditionalOnProperty(prefix = "cco.bff.risk-state-snapshot", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReadModelJdbcConfig {

    @Bean
    JdbcTemplate riskStateJdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean
    JdbcTemplate deviceRegistryJdbcTemplate(
            @Value("${DEVICE_REGISTRY_DATASOURCE_URL:}") String explicitUrl,
            @Value("${POSTGRES_HOST:localhost}") String postgresHost,
            @Value("${POSTGRES_PORT:5432}") String postgresPort,
            @Value("${DEVICE_REGISTRY_DATABASE:cco_device_registry}") String database,
            @Value("${POSTGRES_USER:cco}") String username,
            @Value("${POSTGRES_PASSWORD:cco}") String password) {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setUrl(explicitUrl == null || explicitUrl.isBlank()
                ? "jdbc:postgresql://" + postgresHost + ":" + postgresPort + "/" + database
                : explicitUrl);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        return new JdbcTemplate(dataSource);
    }
}
