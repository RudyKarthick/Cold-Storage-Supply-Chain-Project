package com.cco.bff.readmodel;

import com.cco.events.common.RiskLevel;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PostgresRiskStateSnapshotReaderTest {

    @Test
    void mapsRiskStateLevelColumnToFleetRiskLevel() {
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource());
        jdbcTemplate.execute("""
                CREATE TABLE risk_state (
                    container_id TEXT PRIMARY KEY,
                    level TEXT NOT NULL,
                    last_prediction_id TEXT,
                    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
                )
                """);
        jdbcTemplate.update("""
                INSERT INTO risk_state (container_id, level, last_prediction_id, updated_at)
                VALUES (?, ?, ?, ?)
                """, "CONT-9", "CRITICAL", "prediction-9", Instant.parse("2026-06-10T12:00:00Z"));
        JdbcTemplate deviceJdbcTemplate = new JdbcTemplate(dataSource("device_locations"));
        deviceJdbcTemplate.execute("""
                CREATE TABLE devices (
                    device_id TEXT PRIMARY KEY,
                    container_id TEXT,
                    latitude DOUBLE PRECISION,
                    longitude DOUBLE PRECISION
                )
                """);
        deviceJdbcTemplate.update("""
                INSERT INTO devices (device_id, container_id, latitude, longitude)
                VALUES (?, ?, ?, ?)
                """, "device-9", "CONT-9", 25.7617, -80.1918);

        PostgresRiskStateSnapshotReader reader = new PostgresRiskStateSnapshotReader(
                jdbcTemplate,
                new DeviceLocationSnapshotReader(deviceJdbcTemplate)
        );

        assertThat(reader.all()).singleElement().satisfies(row -> {
            assertThat(row.containerId()).isEqualTo("CONT-9");
            assertThat(row.riskLevel()).isEqualTo(RiskLevel.CRITICAL);
            assertThat(row.lastPredictionId()).isEqualTo("prediction-9");
            assertThat(row.riskUpdatedAt()).isEqualTo(Instant.parse("2026-06-10T12:00:00Z"));
            assertThat(row.latitude()).isEqualTo(25.7617);
            assertThat(row.longitude()).isEqualTo(-80.1918);
        });
        assertThat(reader.find("CONT-9")).hasValueSatisfying(row -> {
            assertThat(row.riskLevel()).isEqualTo(RiskLevel.CRITICAL);
            assertThat(row.latitude()).isEqualTo(25.7617);
            assertThat(row.longitude()).isEqualTo(-80.1918);
        });
    }

    private DriverManagerDataSource dataSource() {
        return dataSource("risk_state_snapshot");
    }

    private DriverManagerDataSource dataSource(String name) {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.h2.Driver");
        dataSource.setUrl("jdbc:h2:mem:" + name + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
        dataSource.setUsername("sa");
        dataSource.setPassword("");
        return dataSource;
    }
}
