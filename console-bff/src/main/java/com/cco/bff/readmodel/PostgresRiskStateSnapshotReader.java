package com.cco.bff.readmodel;

import com.cco.events.common.RiskLevel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
@ConditionalOnProperty(prefix = "cco.bff.risk-state-snapshot", name = "enabled", havingValue = "true", matchIfMissing = true)
public class PostgresRiskStateSnapshotReader implements RiskStateSnapshotReader {

    private static final RowMapper<FleetReadModel> ROW_MAPPER = PostgresRiskStateSnapshotReader::mapRow;

    private final JdbcTemplate jdbcTemplate;
    private final DeviceLocationSnapshotReader deviceLocationSnapshotReader;

    public PostgresRiskStateSnapshotReader(JdbcTemplate jdbcTemplate) {
        this(jdbcTemplate, null);
    }

    @Autowired
    public PostgresRiskStateSnapshotReader(@Qualifier("riskStateJdbcTemplate") JdbcTemplate jdbcTemplate,
                                           DeviceLocationSnapshotReader deviceLocationSnapshotReader) {
        this.jdbcTemplate = jdbcTemplate;
        this.deviceLocationSnapshotReader = deviceLocationSnapshotReader;
    }

    @Override
    public List<FleetReadModel> all() {
        var coordinates = deviceLocationSnapshotReader == null
                ? java.util.Map.<String, DeviceLocationSnapshotReader.Coordinates>of()
                : deviceLocationSnapshotReader.allByContainerId();
        return jdbcTemplate.query("""
                SELECT container_id, level, last_prediction_id, updated_at
                FROM risk_state
                ORDER BY container_id
                """, (rs, rowNum) -> withCoordinates(ROW_MAPPER.mapRow(rs, rowNum), coordinates.get(rs.getString("container_id"))));
    }

    @Override
    public Optional<FleetReadModel> find(String containerId) {
        try {
            return Optional.ofNullable(jdbcTemplate.queryForObject("""
                    SELECT container_id, level, last_prediction_id, updated_at
                    FROM risk_state
                    WHERE container_id = ?
                    """, (rs, rowNum) -> withCoordinates(
                            ROW_MAPPER.mapRow(rs, rowNum),
                            deviceLocationSnapshotReader == null
                                    ? null
                                    : deviceLocationSnapshotReader.findByContainerId(containerId).orElse(null)
                    ), containerId));
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        }
    }

    private static FleetReadModel mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new FleetReadModel(
                rs.getString("container_id"),
                RiskLevel.valueOf(rs.getString("level")),
                rs.getString("last_prediction_id"),
                toInstant(rs, "updated_at"),
                false,
                null,
                null,
                null,
                null
        );
    }

    private static FleetReadModel withCoordinates(FleetReadModel row, DeviceLocationSnapshotReader.Coordinates coordinates) {
        return new FleetReadModel(
                row.containerId(),
                row.riskLevel(),
                row.lastPredictionId(),
                row.riskUpdatedAt(),
                row.telemetryLost(),
                row.latestAlertType(),
                row.latestAlertAt(),
                coordinates == null ? null : coordinates.latitude(),
                coordinates == null ? null : coordinates.longitude()
        );
    }

    private static Instant toInstant(ResultSet rs, String column) throws SQLException {
        var timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }
}
