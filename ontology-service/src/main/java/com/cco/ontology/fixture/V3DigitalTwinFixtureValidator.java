package com.cco.ontology.fixture;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class V3DigitalTwinFixtureValidator {
    public V3FixtureValidationResult validate(V3DigitalTwinFixtureSet twins, V3DomainFixtureSet domain) {
        List<V3FixtureValidationError> errors = new ArrayList<>();
        validateMetadata(twins, errors);

        Map<String, Map<String, Object>> domainShipments = index("domain shipment", domain.shipments(), "shipmentId", errors);
        Map<String, Map<String, Object>> domainCustomers = index("domain customer", domain.customers(), "customerId", errors);
        Map<String, Map<String, Object>> domainCommodities = index("domain commodity", domain.commodities(), "commodityId", errors);
        Map<String, Map<String, Object>> domainSla = index("domain SLA", domain.slaPolicies(), "slaPolicyId", errors);
        Map<String, Map<String, Object>> domainFacilities = index("domain facility", domain.facilities(), "facilityId", errors);
        Map<String, Map<String, Object>> domainWarehouses = index("domain warehouse", domain.warehouses(), "warehouseId", errors);
        Map<String, Map<String, Object>> domainCarriers = index("domain carrier", domain.carriers(), "carrierId", errors);
        Map<String, Map<String, Object>> domainLanes = index("domain lane", domain.transportLanes(), "laneId", errors);
        Map<String, Map<String, Object>> domainIncidents = index("domain incident", domain.incidents(), "incidentId", errors);
        Map<String, Map<String, Object>> domainReplayRuns = index("domain replay run", domain.replayRuns(), "replayRunId", errors);

        Map<String, Map<String, Object>> twinShipments = index("twin shipment", twins.shipments(), "twinId", errors);
        Map<String, Map<String, Object>> twinContainers = index("twin container", twins.containers(), "twinId", errors);
        Map<String, Map<String, Object>> twinFacilities = index("twin facility", twins.facilities(), "twinId", errors);
        Map<String, Map<String, Object>> twinLanes = index("twin lane", twins.lanes(), "twinId", errors);
        Map<String, Map<String, Object>> routeSegments = index("twin route segment", twins.routeSegments(), "segmentId", errors);
        Map<String, Map<String, Object>> events = index("twin event", twins.events(), "eventId", errors);
        Map<String, Map<String, Object>> predictedStates = index("twin predicted state", twins.predictedStates(), "predictionId", errors);
        Map<String, Map<String, Object>> recommendations = index("twin advisory recommendation",
                twins.advisoryRecommendations(), "recommendationId", errors);
        Map<String, Map<String, Object>> replaySnapshots = index("twin replay snapshot", twins.replaySnapshots(),
                "replaySnapshotId", errors);

        requireFields("twin shipment", twins.shipments(), "twinId", errors, "twinType", "scenarioId", "shipmentId",
                "customerId", "containerIds", "commodityIds", "slaPolicyId", "laneId", "carrierId", "currentStatus",
                "slaExposure", "currentRiskState");
        requireFields("twin container", twins.containers(), "twinId", errors, "twinType", "containerId", "shipmentId",
                "deviceIds", "stateTimestamp", "currentLocation", "temperatureState", "humidityState", "batteryState",
                "telemetryContinuity", "riskState", "lastSeenAt");
        requireFields("twin facility", twins.facilities(), "twinId", errors, "twinType", "facilityId", "warehouseId",
                "facilityType", "location", "coldStorageCapability", "operatingStatus", "congestionStatus");
        requireFields("twin lane", twins.lanes(), "twinId", errors, "twinType", "laneId", "originFacilityId",
                "destinationFacilityId", "carrierId", "plannedTransitTimeMinutes", "region", "routeScenario",
                "disruptionStatus");
        requireFields("route segment", twins.routeSegments(), "segmentId", errors, "laneId", "sequence",
                "plannedDurationMinutes", "disruption", "riskContribution");
        requireFields("twin event", twins.events(), "eventId", errors, "twinId", "sequence", "timestamp", "eventType",
                "entityType", "entityId", "summary", "source");
        requireFields("predicted state", twins.predictedStates(), "predictionId", errors, "twinId", "shipmentId",
                "containerId", "predictionType", "predictionScore", "confidence", "timeHorizonHours",
                "productionData", "trainingData", "explanationSummary");
        requireFields("advisory recommendation", twins.advisoryRecommendations(), "recommendationId", errors, "twinId",
                "shipmentId", "containerId", "actionType", "rank", "score", "confidence", "advisoryOnly",
                "executable", "requiresHumanApproval", "guardrailStatus", "policyFactors", "explanation");
        requireFields("replay snapshot", twins.replaySnapshots(), "replaySnapshotId", errors, "twinId", "replayRunId",
                "incidentId", "shipmentId", "containerId", "replayType", "replayStatus", "historicalDecision",
                "currentAdvisoryRecommendation", "historyMutated", "advisoryOnly", "payloadSchemaChanged");

        validateShipments(twins.shipments(), twinShipments, domainShipments, domainCustomers, domainCommodities,
                domainSla, domainLanes, domainCarriers, domainFacilities, domainIncidents, domainReplayRuns, errors);
        validateContainers(twins.containers(), domainShipments, errors);
        validateFacilities(twins.facilities(), domainFacilities, domainWarehouses, domainShipments, domainIncidents, errors);
        validateLanes(twins.lanes(), domainLanes, domainFacilities, domainCarriers, domainShipments, domainIncidents, errors);
        validateRouteSegments(twins.routeSegments(), domainLanes, domainFacilities, errors);
        validateEvents(twins.events(), twinShipments, recommendations, domainIncidents, errors);
        validatePredictions(twins.predictedStates(), twinShipments, domainShipments, errors);
        validateRecommendations(twins.advisoryRecommendations(), twinShipments, domainShipments, domainIncidents, errors);
        validateReplaySnapshots(twins.replaySnapshots(), twinShipments, domainReplayRuns, domainIncidents,
                domainShipments, errors);
        validateRouteSegmentOrdering(twins.routeSegments(), errors);
        validateTimelineOrdering(twins.events(), errors);

        if (twinContainers.isEmpty() || twinFacilities.isEmpty() || twinLanes.isEmpty() || routeSegments.isEmpty()
                || events.isEmpty() || predictedStates.isEmpty() || recommendations.isEmpty() || replaySnapshots.isEmpty()) {
            errors.add(error("required_fixture_set", "Digital twin fixture set must include all Phase 5B fixture types"));
        }
        return new V3FixtureValidationResult(List.copyOf(errors));
    }

    private void validateMetadata(V3DigitalTwinFixtureSet twins, List<V3FixtureValidationError> errors) {
        for (Map.Entry<String, Map<String, Object>> entry : twins.metadataByFile().entrySet()) {
            String fileName = entry.getKey();
            Map<String, Object> metadata = entry.getValue();
            if (!Boolean.TRUE.equals(metadata.get("fixtureBacked"))) {
                errors.add(error("fixture_metadata", "fixtureBacked must be true in " + fileName));
            }
            if (!Boolean.FALSE.equals(metadata.get("productionData"))) {
                errors.add(error("fixture_metadata", "productionData must be false in " + fileName));
            }
            if (!"docs/fixtures/v3/digital-twin".equals(string(metadata, "source"))) {
                errors.add(error("fixture_metadata", "source must be docs/fixtures/v3/digital-twin in " + fileName));
            }
        }
    }

    private void validateShipments(
            List<Map<String, Object>> rows,
            Map<String, Map<String, Object>> twinShipments,
            Map<String, Map<String, Object>> domainShipments,
            Map<String, Map<String, Object>> domainCustomers,
            Map<String, Map<String, Object>> domainCommodities,
            Map<String, Map<String, Object>> domainSla,
            Map<String, Map<String, Object>> domainLanes,
            Map<String, Map<String, Object>> domainCarriers,
            Map<String, Map<String, Object>> domainFacilities,
            Map<String, Map<String, Object>> domainIncidents,
            Map<String, Map<String, Object>> domainReplayRuns,
            List<V3FixtureValidationError> errors
    ) {
        Set<String> validTypes = Set.of("CURRENT_STATE", "REPLAY", "FUTURE_STATE");
        for (Map<String, Object> row : rows) {
            String twinId = string(row, "twinId");
            requireValue(validTypes.contains(string(row, "twinType")), "invalid_twin_type",
                    "Invalid twinType on twin shipment " + twinId, errors);
            requireReference("domain shipment", string(row, "shipmentId"), "twin shipment", twinId, domainShipments, errors);
            requireReference("customer", string(row, "customerId"), "twin shipment", twinId, domainCustomers, errors);
            requireReference("SLA policy", string(row, "slaPolicyId"), "twin shipment", twinId, domainSla, errors);
            requireReference("lane", string(row, "laneId"), "twin shipment", twinId, domainLanes, errors);
            requireReference("carrier", string(row, "carrierId"), "twin shipment", twinId, domainCarriers, errors);
            requireOptionalReference("origin facility", string(row, "originFacilityId"), "twin shipment", twinId,
                    domainFacilities, errors);
            requireOptionalReference("destination facility", string(row, "destinationFacilityId"), "twin shipment", twinId,
                    domainFacilities, errors);
            for (String id : stringList(row, "commodityIds")) {
                requireReference("commodity", id, "twin shipment", twinId, domainCommodities, errors);
            }
            for (String id : stringList(row, "activeIncidentIds")) {
                requireReference("incident", id, "twin shipment", twinId, domainIncidents, errors);
            }
            requireOptionalReference("baseline twin", string(row, "baselineTwinId"), "twin shipment", twinId,
                    twinShipments, errors);
            if ("REPLAY".equals(string(row, "twinType"))) {
                requireReference("replay run", string(row, "replayRunId"), "replay twin shipment", twinId,
                        domainReplayRuns, errors);
            }
            if ("FUTURE_STATE".equals(string(row, "twinType")) && !(row.get("simulation") instanceof Map<?, ?>)) {
                errors.add(error("missing_simulation", "Future-state twin shipment " + twinId + " must include simulation metadata"));
            }
            parseOptionalInstant(row, "plannedDeparture", "twin shipment", twinId, errors);
            parseOptionalInstant(row, "plannedArrival", "twin shipment", twinId, errors);
        }
    }

    private void validateContainers(List<Map<String, Object>> rows, Map<String, Map<String, Object>> domainShipments,
                                    List<V3FixtureValidationError> errors) {
        for (Map<String, Object> row : rows) {
            String twinId = string(row, "twinId");
            requireReference("domain shipment", string(row, "shipmentId"), "twin container", twinId, domainShipments, errors);
            parseInstant(row, "stateTimestamp", "twin container", twinId, errors);
            parseInstant(row, "lastSeenAt", "twin container", twinId, errors);
        }
    }

    private void validateFacilities(
            List<Map<String, Object>> rows,
            Map<String, Map<String, Object>> domainFacilities,
            Map<String, Map<String, Object>> domainWarehouses,
            Map<String, Map<String, Object>> domainShipments,
            Map<String, Map<String, Object>> domainIncidents,
            List<V3FixtureValidationError> errors
    ) {
        for (Map<String, Object> row : rows) {
            String twinId = string(row, "twinId");
            requireReference("facility", string(row, "facilityId"), "twin facility", twinId, domainFacilities, errors);
            requireReference("warehouse", string(row, "warehouseId"), "twin facility", twinId, domainWarehouses, errors);
            for (String id : stringList(row, "activeShipmentIds")) {
                requireReference("shipment", id, "twin facility", twinId, domainShipments, errors);
            }
            for (String id : stringList(row, "activeIncidentIds")) {
                requireReference("incident", id, "twin facility", twinId, domainIncidents, errors);
            }
        }
    }

    private void validateLanes(
            List<Map<String, Object>> rows,
            Map<String, Map<String, Object>> domainLanes,
            Map<String, Map<String, Object>> domainFacilities,
            Map<String, Map<String, Object>> domainCarriers,
            Map<String, Map<String, Object>> domainShipments,
            Map<String, Map<String, Object>> domainIncidents,
            List<V3FixtureValidationError> errors
    ) {
        for (Map<String, Object> row : rows) {
            String twinId = string(row, "twinId");
            requireReference("lane", string(row, "laneId"), "twin lane", twinId, domainLanes, errors);
            requireReference("origin facility", string(row, "originFacilityId"), "twin lane", twinId, domainFacilities, errors);
            requireReference("destination facility", string(row, "destinationFacilityId"), "twin lane", twinId, domainFacilities, errors);
            requireReference("carrier", string(row, "carrierId"), "twin lane", twinId, domainCarriers, errors);
            for (String id : stringList(row, "activeShipmentIds")) {
                requireReference("shipment", id, "twin lane", twinId, domainShipments, errors);
            }
            for (String id : stringList(row, "historicalIncidentIds")) {
                requireReference("incident", id, "twin lane", twinId, domainIncidents, errors);
            }
        }
    }

    private void validateRouteSegments(List<Map<String, Object>> rows, Map<String, Map<String, Object>> domainLanes,
                                       Map<String, Map<String, Object>> domainFacilities,
                                       List<V3FixtureValidationError> errors) {
        for (Map<String, Object> row : rows) {
            String id = string(row, "segmentId");
            requireReference("lane", string(row, "laneId"), "route segment", id, domainLanes, errors);
            requireOptionalReference("from facility", string(row, "fromFacilityId"), "route segment", id, domainFacilities, errors);
            requireOptionalReference("to facility", string(row, "toFacilityId"), "route segment", id, domainFacilities, errors);
        }
    }

    private void validateEvents(List<Map<String, Object>> rows, Map<String, Map<String, Object>> twinShipments,
                                Map<String, Map<String, Object>> recommendations,
                                Map<String, Map<String, Object>> domainIncidents,
                                List<V3FixtureValidationError> errors) {
        for (Map<String, Object> row : rows) {
            String id = string(row, "eventId");
            requireReference("twin shipment", string(row, "twinId"), "twin event", id, twinShipments, errors);
            requireReference("incident", string(row, "incidentId"), "twin event", id, domainIncidents, errors);
            parseInstant(row, "timestamp", "twin event", id, errors);
            if ("RECOMMENDATION".equals(string(row, "entityType"))) {
                requireReference("advisory recommendation", string(row, "entityId"), "twin event", id, recommendations, errors);
            }
        }
    }

    private void validatePredictions(List<Map<String, Object>> rows, Map<String, Map<String, Object>> twinShipments,
                                     Map<String, Map<String, Object>> domainShipments,
                                     List<V3FixtureValidationError> errors) {
        for (Map<String, Object> row : rows) {
            String id = string(row, "predictionId");
            requireReference("twin shipment", string(row, "twinId"), "predicted state", id, twinShipments, errors);
            requireReference("shipment", string(row, "shipmentId"), "predicted state", id, domainShipments, errors);
            if (!Boolean.FALSE.equals(row.get("productionData"))) {
                errors.add(error("production_boundary", "Predicted state " + id + " must set productionData=false"));
            }
            if (!"synthetic".equals(string(row, "trainingData"))) {
                errors.add(error("training_boundary", "Predicted state " + id + " must set trainingData=synthetic"));
            }
        }
    }

    private void validateRecommendations(List<Map<String, Object>> rows, Map<String, Map<String, Object>> twinShipments,
                                         Map<String, Map<String, Object>> domainShipments,
                                         Map<String, Map<String, Object>> domainIncidents,
                                         List<V3FixtureValidationError> errors) {
        for (Map<String, Object> row : rows) {
            String id = string(row, "recommendationId");
            requireReference("twin shipment", string(row, "twinId"), "advisory recommendation", id, twinShipments, errors);
            requireReference("shipment", string(row, "shipmentId"), "advisory recommendation", id, domainShipments, errors);
            requireOptionalReference("incident", string(row, "incidentId"), "advisory recommendation", id, domainIncidents, errors);
            if (!Boolean.TRUE.equals(row.get("advisoryOnly"))) {
                errors.add(error("advisory_boundary", "Recommendation " + id + " must set advisoryOnly=true"));
            }
            if (!Boolean.FALSE.equals(row.get("executable"))) {
                errors.add(error("execution_boundary", "Recommendation " + id + " must set executable=false"));
            }
        }
    }

    private void validateReplaySnapshots(List<Map<String, Object>> rows, Map<String, Map<String, Object>> twinShipments,
                                         Map<String, Map<String, Object>> domainReplayRuns,
                                         Map<String, Map<String, Object>> domainIncidents,
                                         Map<String, Map<String, Object>> domainShipments,
                                         List<V3FixtureValidationError> errors) {
        for (Map<String, Object> row : rows) {
            String id = string(row, "replaySnapshotId");
            requireReference("twin shipment", string(row, "twinId"), "replay snapshot", id, twinShipments, errors);
            requireReference("replay run", string(row, "replayRunId"), "replay snapshot", id, domainReplayRuns, errors);
            requireReference("incident", string(row, "incidentId"), "replay snapshot", id, domainIncidents, errors);
            requireReference("shipment", string(row, "shipmentId"), "replay snapshot", id, domainShipments, errors);
            if (!Boolean.FALSE.equals(row.get("historyMutated"))) {
                errors.add(error("replay_boundary", "Replay snapshot " + id + " must set historyMutated=false"));
            }
            if (!Boolean.TRUE.equals(row.get("advisoryOnly"))) {
                errors.add(error("advisory_boundary", "Replay snapshot " + id + " must set advisoryOnly=true"));
            }
            if (!Boolean.FALSE.equals(row.get("payloadSchemaChanged"))) {
                errors.add(error("schema_boundary", "Replay snapshot " + id + " must set payloadSchemaChanged=false"));
            }
        }
    }

    private void validateRouteSegmentOrdering(List<Map<String, Object>> rows, List<V3FixtureValidationError> errors) {
        Map<String, Set<Integer>> seen = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Integer sequence = integer(row, "sequence");
            if (sequence == null || sequence < 1) {
                errors.add(error("invalid_sequence", "Route segment " + string(row, "segmentId") + " has invalid sequence"));
                continue;
            }
            String laneId = string(row, "laneId");
            if (!seen.computeIfAbsent(laneId, ignored -> new HashSet<>()).add(sequence)) {
                errors.add(error("duplicate_sequence", "Duplicate route segment sequence " + sequence + " on lane " + laneId));
            }
        }
    }

    private void validateTimelineOrdering(List<Map<String, Object>> rows, List<V3FixtureValidationError> errors) {
        Map<String, List<Map<String, Object>>> byIncident = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            byIncident.computeIfAbsent(string(row, "incidentId"), ignored -> new ArrayList<>()).add(row);
        }
        for (Map.Entry<String, List<Map<String, Object>>> entry : byIncident.entrySet()) {
            Instant previous = null;
            Set<Integer> sequences = new HashSet<>();
            List<Map<String, Object>> sorted = entry.getValue().stream()
                    .sorted(Comparator.comparing(row -> integer(row, "sequence"), Comparator.nullsLast(Integer::compareTo)))
                    .toList();
            for (Map<String, Object> row : sorted) {
                Integer sequence = integer(row, "sequence");
                if (sequence == null || sequence < 1 || !sequences.add(sequence)) {
                    errors.add(error("invalid_sequence", "Invalid or duplicate event sequence on incident " + entry.getKey()));
                }
                Instant current = instant(row, "timestamp", errors, "twin event", string(row, "eventId"));
                if (previous != null && current != null && current.isBefore(previous)) {
                    errors.add(error("timeline_order", "Event timestamp order regressed on incident " + entry.getKey()));
                }
                if (current != null) {
                    previous = current;
                }
            }
        }
    }

    private Map<String, Map<String, Object>> index(
            String label,
            List<Map<String, Object>> rows,
            String idField,
            List<V3FixtureValidationError> errors
    ) {
        Map<String, Map<String, Object>> byId = new LinkedHashMap<>();
        Set<String> duplicates = new HashSet<>();
        for (Map<String, Object> row : rows) {
            String id = string(row, idField);
            if (id == null || id.isBlank()) {
                errors.add(error("required_field", "Missing " + idField + " on " + label));
                continue;
            }
            if (byId.containsKey(id)) {
                duplicates.add(id);
            }
            byId.putIfAbsent(id, row);
        }
        for (String duplicate : duplicates) {
            errors.add(error("duplicate_id", "Duplicate " + label + " id: " + duplicate));
        }
        return byId;
    }

    private void requireFields(String label, List<Map<String, Object>> rows, String idField,
                               List<V3FixtureValidationError> errors, String... fields) {
        for (Map<String, Object> row : rows) {
            String id = Objects.toString(row.getOrDefault(idField, "<missing-id>"));
            for (String field : fields) {
                Object value = row.get(field);
                if (value == null || (value instanceof String text && text.isBlank())
                        || (value instanceof Collection<?> list && list.isEmpty())) {
                    errors.add(error("required_field", "Missing " + field + " on " + label + " " + id));
                }
            }
        }
    }

    private void requireReference(String label, String id, String ownerLabel, String ownerId,
                                  Map<String, Map<String, Object>> index,
                                  List<V3FixtureValidationError> errors) {
        if (id == null || id.isBlank() || !index.containsKey(id)) {
            errors.add(error("missing_reference", "Missing " + label + ": " + id + " referenced by " + ownerLabel
                    + " " + ownerId));
        }
    }

    private void requireOptionalReference(String label, String id, String ownerLabel, String ownerId,
                                          Map<String, Map<String, Object>> index,
                                          List<V3FixtureValidationError> errors) {
        if (id != null && !id.isBlank()) {
            requireReference(label, id, ownerLabel, ownerId, index, errors);
        }
    }

    private void parseInstant(Map<String, Object> row, String field, String label, String id,
                              List<V3FixtureValidationError> errors) {
        instant(row, field, errors, label, id);
    }

    private void parseOptionalInstant(Map<String, Object> row, String field, String label, String id,
                                      List<V3FixtureValidationError> errors) {
        if (row.get(field) != null) {
            instant(row, field, errors, label, id);
        }
    }

    private Instant instant(Map<String, Object> row, String field, List<V3FixtureValidationError> errors,
                            String label, String id) {
        try {
            return Instant.parse(string(row, field));
        } catch (DateTimeParseException | NullPointerException ex) {
            errors.add(error("invalid_timestamp", "Invalid " + field + " on " + label + " " + id));
            return null;
        }
    }

    private void requireValue(boolean value, String code, String message, List<V3FixtureValidationError> errors) {
        if (!value) {
            errors.add(error(code, message));
        }
    }

    private V3FixtureValidationError error(String code, String message) {
        return new V3FixtureValidationError(code, message);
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

    @SuppressWarnings("unchecked")
    private List<String> stringList(Map<String, Object> row, String field) {
        Object value = row.get(field);
        if (value == null) {
            return List.of();
        }
        if (value instanceof List<?> list) {
            return list.stream().filter(Objects::nonNull).map(Object::toString).toList();
        }
        return List.of(value.toString());
    }
}
