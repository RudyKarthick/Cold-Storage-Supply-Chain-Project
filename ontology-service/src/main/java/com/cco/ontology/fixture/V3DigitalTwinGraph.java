package com.cco.ontology.fixture;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class V3DigitalTwinGraph {
    private final Map<String, Map<String, Object>> shipmentsByTwinId;
    private final Map<String, Map<String, Object>> containersByTwinId;
    private final Map<String, Map<String, Object>> facilitiesByTwinId;
    private final Map<String, Map<String, Object>> lanesByTwinId;
    private final Map<String, Map<String, Object>> routeSegmentsById;
    private final Map<String, Map<String, Object>> eventsById;
    private final Map<String, Map<String, Object>> predictionsById;
    private final Map<String, Map<String, Object>> recommendationsById;
    private final Map<String, Map<String, Object>> replaySnapshotsById;

    private V3DigitalTwinGraph(V3DigitalTwinFixtureSet fixtures) {
        this.shipmentsByTwinId = index(fixtures.shipments(), "twinId");
        this.containersByTwinId = index(fixtures.containers(), "twinId");
        this.facilitiesByTwinId = index(fixtures.facilities(), "twinId");
        this.lanesByTwinId = index(fixtures.lanes(), "twinId");
        this.routeSegmentsById = index(fixtures.routeSegments(), "segmentId");
        this.eventsById = index(fixtures.events(), "eventId");
        this.predictionsById = index(fixtures.predictedStates(), "predictionId");
        this.recommendationsById = index(fixtures.advisoryRecommendations(), "recommendationId");
        this.replaySnapshotsById = index(fixtures.replaySnapshots(), "replaySnapshotId");
    }

    public static V3DigitalTwinGraph from(V3DigitalTwinFixtureSet fixtures) {
        return new V3DigitalTwinGraph(fixtures);
    }

    public Optional<Map<String, Object>> getShipmentTwin(String shipmentId) {
        List<Map<String, Object>> shipmentTwins = filter(shipmentsByTwinId, row -> shipmentId.equals(string(row, "shipmentId")))
                .stream()
                .sorted(twinTypeComparator())
                .toList();
        if (shipmentTwins.isEmpty()) {
            return Optional.empty();
        }
        List<String> twinIds = shipmentTwins.stream().map(row -> string(row, "twinId")).toList();
        List<Map<String, Object>> containers = filter(containersByTwinId, row -> shipmentId.equals(string(row, "shipmentId")));
        List<Map<String, Object>> predictions = filter(predictionsById, row -> shipmentId.equals(string(row, "shipmentId")));
        List<Map<String, Object>> recommendations = filter(recommendationsById, row -> shipmentId.equals(string(row, "shipmentId")));
        List<Map<String, Object>> replaySnapshots = filter(replaySnapshotsById, row -> shipmentId.equals(string(row, "shipmentId")));
        List<Map<String, Object>> events = filter(eventsById, row -> twinIds.contains(string(row, "twinId"))).stream()
                .sorted(eventComparator())
                .toList();
        List<Map<String, Object>> lanes = uniqueById(shipmentTwins.stream()
                .flatMap(row -> filter(lanesByTwinId, lane -> Objects.equals(string(lane, "laneId"), string(row, "laneId"))).stream())
                .toList(), "twinId");
        List<Map<String, Object>> facilities = uniqueById(shipmentTwins.stream()
                .flatMap(row -> Stream.of(
                        string(row, "originFacilityId"),
                        string(row, "destinationFacilityId")
                ))
                .filter(Objects::nonNull)
                .flatMap(facilityId -> filter(facilitiesByTwinId, facility -> facilityId.equals(string(facility, "facilityId"))).stream())
                .toList(), "twinId");
        return Optional.of(context("shipmentId", shipmentId,
                "shipmentTwins", shipmentTwins,
                "containerTwins", containers,
                "laneTwins", lanes,
                "facilityTwins", facilities,
                "timeline", events,
                "predictedStates", predictions,
                "advisoryRecommendations", recommendations,
                "replaySnapshots", replaySnapshots,
                "fixtureOnly", true));
    }

    public Optional<Map<String, Object>> getShipmentTimeline(String shipmentId) {
        List<String> twinIds = filter(shipmentsByTwinId, row -> shipmentId.equals(string(row, "shipmentId"))).stream()
                .map(row -> string(row, "twinId"))
                .toList();
        if (twinIds.isEmpty()) {
            return Optional.empty();
        }
        List<Map<String, Object>> events = filter(eventsById, row -> twinIds.contains(string(row, "twinId"))).stream()
                .sorted(eventComparator())
                .toList();
        return Optional.of(context("shipmentId", shipmentId, "timeline", events, "eventCount", events.size(),
                "historyMutated", false, "fixtureOnly", true));
    }

    public Optional<Map<String, Object>> getLaneTwin(String laneId) {
        List<Map<String, Object>> laneTwins = filter(lanesByTwinId, row -> laneId.equals(string(row, "laneId")));
        if (laneTwins.isEmpty()) {
            return Optional.empty();
        }
        List<Map<String, Object>> segments = filter(routeSegmentsById, row -> laneId.equals(string(row, "laneId"))).stream()
                .sorted(Comparator.comparing(row -> integer(row, "sequence"), Comparator.nullsLast(Integer::compareTo)))
                .toList();
        List<Map<String, Object>> shipmentTwins = filter(shipmentsByTwinId, row -> laneId.equals(string(row, "laneId")));
        return Optional.of(context("laneId", laneId, "laneTwins", laneTwins, "routeSegments", segments,
                "shipmentTwins", shipmentTwins, "fixtureOnly", true));
    }

    public Optional<Map<String, Object>> getReplaySnapshot(String replaySnapshotId) {
        Map<String, Object> replaySnapshot = replaySnapshotsById.get(replaySnapshotId);
        if (replaySnapshot == null) {
            return Optional.empty();
        }
        String shipmentId = string(replaySnapshot, "shipmentId");
        List<Map<String, Object>> events = getShipmentTimeline(shipmentId)
                .map(data -> listValue(data, "timeline"))
                .orElse(List.of());
        return Optional.of(context("replaySnapshotId", replaySnapshotId,
                "replaySnapshot", replaySnapshot,
                "shipmentId", shipmentId,
                "timeline", events,
                "historyMutated", replaySnapshot.get("historyMutated"),
                "payloadSchemaChanged", replaySnapshot.get("payloadSchemaChanged"),
                "advisoryOnly", replaySnapshot.get("advisoryOnly"),
                "fixtureOnly", true));
    }

    private Map<String, Object> context(Object... keyValues) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            result.put(keyValues[i].toString(), keyValues[i + 1]);
        }
        return Map.copyOf(result);
    }

    private Comparator<Map<String, Object>> eventComparator() {
        return Comparator
                .comparing((Map<String, Object> row) -> string(row, "incidentId"), Comparator.nullsLast(String::compareTo))
                .thenComparing(row -> integer(row, "sequence"), Comparator.nullsLast(Integer::compareTo));
    }

    private Comparator<Map<String, Object>> twinTypeComparator() {
        return Comparator
                .comparingInt((Map<String, Object> row) -> twinTypeRank(string(row, "twinType")))
                .thenComparing(row -> string(row, "twinId"), Comparator.nullsLast(String::compareTo));
    }

    private int twinTypeRank(String twinType) {
        if ("CURRENT_STATE".equals(twinType)) {
            return 0;
        }
        if ("REPLAY".equals(twinType)) {
            return 1;
        }
        if ("FUTURE_STATE".equals(twinType)) {
            return 2;
        }
        return 3;
    }

    private List<Map<String, Object>> filter(Map<String, Map<String, Object>> rows, Predicate<Map<String, Object>> predicate) {
        return rows.values().stream().filter(predicate).toList();
    }

    private List<Map<String, Object>> uniqueById(List<Map<String, Object>> rows, String idField) {
        Map<String, Map<String, Object>> byId = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            byId.putIfAbsent(string(row, idField), row);
        }
        return List.copyOf(byId.values());
    }

    private Map<String, Map<String, Object>> index(List<Map<String, Object>> rows, String idField) {
        Map<String, Map<String, Object>> byId = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            byId.put(row.get(idField).toString(), Map.copyOf(row));
        }
        return Map.copyOf(byId);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> listValue(Map<String, Object> row, String field) {
        Object value = row.get(field);
        return value instanceof List<?> list ? (List<Map<String, Object>>) list : List.of();
    }

    private String string(Map<String, Object> row, String field) {
        Object value = row == null ? null : row.get(field);
        return value == null ? null : value.toString();
    }

    private Integer integer(Map<String, Object> row, String field) {
        Object value = row.get(field);
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null ? null : Integer.parseInt(value.toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
