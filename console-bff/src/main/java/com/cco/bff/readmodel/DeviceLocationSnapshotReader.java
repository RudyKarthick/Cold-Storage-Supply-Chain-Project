package com.cco.bff.readmodel;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(prefix = "cco.bff.risk-state-snapshot", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DeviceLocationSnapshotReader {

    private final JdbcTemplate jdbcTemplate;

    public DeviceLocationSnapshotReader(@Qualifier("deviceRegistryJdbcTemplate") JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Coordinates> allByContainerId() {
        return jdbcTemplate.query("""
                SELECT container_id, latitude, longitude
                FROM devices
                WHERE container_id IS NOT NULL
                """, (rs, rowNum) -> Map.entry(
                rs.getString("container_id"),
                coordinatesOrNulls(
                        rs.getObject("latitude", Double.class),
                        rs.getObject("longitude", Double.class)
                )
        )).stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (left, right) -> right));
    }

    public Optional<Coordinates> findByContainerId(String containerId) {
        return Optional.ofNullable(allByContainerId().get(containerId));
    }

    private static Coordinates coordinatesOrNulls(Double latitude, Double longitude) {
        return latitude == null || longitude == null
                ? new Coordinates(null, null)
                : new Coordinates(latitude, longitude);
    }

    public record Coordinates(Double latitude, Double longitude) {
    }
}
