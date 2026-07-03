package com.cco.ontology.fixture;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class V3DomainFixtureValidator {
    public V3FixtureValidationResult validate(V3DomainFixtureSet fixtures) {
        List<V3FixtureValidationError> errors = new ArrayList<>();

        Map<String, Map<String, Object>> customers = index("customer", fixtures.customers(), "customerId", errors);
        Map<String, Map<String, Object>> slaPolicies = index("SLA policy", fixtures.slaPolicies(), "slaPolicyId", errors);
        Map<String, Map<String, Object>> commodities = index("commodity", fixtures.commodities(), "commodityId", errors);
        Map<String, Map<String, Object>> facilities = index("facility", fixtures.facilities(), "facilityId", errors);
        Map<String, Map<String, Object>> warehouses = index("warehouse", fixtures.warehouses(), "warehouseId", errors);
        Map<String, Map<String, Object>> carriers = index("carrier", fixtures.carriers(), "carrierId", errors);
        Map<String, Map<String, Object>> lanes = index("transport lane", fixtures.transportLanes(), "laneId", errors);
        Map<String, Map<String, Object>> operators = index("operator", fixtures.operators(), "operatorId", errors);
        Map<String, Map<String, Object>> shipments = index("shipment", fixtures.shipments(), "shipmentId", errors);
        Map<String, Map<String, Object>> incidents = index("incident", fixtures.incidents(), "incidentId", errors);
        Map<String, Map<String, Object>> replayRuns = index("replay run", fixtures.replayRuns(), "replayRunId", errors);

        requireFields("customer", fixtures.customers(), "customerId",
                new String[]{"name", "priority", "segment", "defaultSlaPolicyId"}, errors);
        requireFields("SLA policy", fixtures.slaPolicies(), "slaPolicyId",
                new String[]{"name", "customerId", "priority", "maxExcursionDurationMinutes", "responseTimeMinutes"}, errors);
        requireFields("commodity", fixtures.commodities(), "commodityId",
                new String[]{"name", "thermalProfileId", "allowedTemperatureC", "sensitivityClass"}, errors);
        requireFields("facility", fixtures.facilities(), "facilityId",
                new String[]{"name", "facilityType", "region", "location"}, errors);
        requireFields("warehouse", fixtures.warehouses(), "warehouseId",
                new String[]{"facilityId", "name", "temperatureZones", "operatingStatus"}, errors);
        requireFields("carrier", fixtures.carriers(), "carrierId",
                new String[]{"name", "mode", "serviceRegion"}, errors);
        requireFields("transport lane", fixtures.transportLanes(), "laneId",
                new String[]{"name", "originFacilityId", "destinationFacilityId", "defaultCarrierId", "mode",
                        "expectedDurationMinutes"}, errors);
        requireFields("operator", fixtures.operators(), "operatorId",
                new String[]{"displayName", "role", "permissionProfile", "region"}, errors);
        requireFields("shipment", fixtures.shipments(), "shipmentId",
                new String[]{"customerId", "containerIds", "commodityIds", "slaPolicyId", "laneId", "carrierId",
                        "originFacilityId", "destinationFacilityId", "plannedDeparture", "plannedArrival", "status"}, errors);
        requireFields("incident", fixtures.incidents(), "incidentId",
                new String[]{"customerId", "shipmentId", "containerId", "laneId", "facilityId", "carrierId",
                        "slaPolicyId", "status", "severity", "openedAt"}, errors);
        requireFields("replay run", fixtures.replayRuns(), "replayRunId",
                new String[]{"scenarioId", "incidentId", "source", "eventCount", "result"}, errors);

        validateCustomers(fixtures.customers(), slaPolicies, errors);
        validateSlaPolicies(fixtures.slaPolicies(), customers, errors);
        validateWarehouses(fixtures.warehouses(), facilities, errors);
        validateLanes(fixtures.transportLanes(), facilities, carriers, errors);
        validateShipments(fixtures.shipments(), customers, slaPolicies, commodities, lanes, carriers, facilities, errors);
        validateIncidents(fixtures.incidents(), customers, shipments, lanes, facilities, carriers, slaPolicies, errors);
        validateReplayRuns(fixtures.replayRuns(), incidents, errors);
        validateOrphans(fixtures, customers, slaPolicies, commodities, facilities, warehouses, carriers, lanes, shipments,
                incidents, replayRuns, errors);

        if (!operators.isEmpty()) {
            // Operators are reference actors in Phase 2D. They may be unused until approval/audit fixtures exist.
        }
        return new V3FixtureValidationResult(List.copyOf(errors));
    }

    private Map<String, Map<String, Object>> index(
            String label,
            List<Map<String, Object>> rows,
            String idField,
            List<V3FixtureValidationError> errors
    ) {
        Map<String, Map<String, Object>> byId = new HashMap<>();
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

    private void requireFields(
            String label,
            List<Map<String, Object>> rows,
            String idField,
            String field,
            List<V3FixtureValidationError> errors
    ) {
        requireFields(label, rows, idField, new String[]{field}, errors);
    }

    private void requireFields(
            String label,
            List<Map<String, Object>> rows,
            String idField,
            String field1,
            String field2,
            List<V3FixtureValidationError> errors
    ) {
        requireFields(label, rows, idField, new String[]{field1, field2}, errors);
    }

    private void requireFields(
            String label,
            List<Map<String, Object>> rows,
            String idField,
            String field1,
            String field2,
            String field3,
            List<V3FixtureValidationError> errors
    ) {
        requireFields(label, rows, idField, new String[]{field1, field2, field3}, errors);
    }

    private void requireFields(
            String label,
            List<Map<String, Object>> rows,
            String idField,
            String field1,
            String field2,
            String field3,
            String field4,
            List<V3FixtureValidationError> errors
    ) {
        requireFields(label, rows, idField, new String[]{field1, field2, field3, field4}, errors);
    }

    private void requireFields(
            String label,
            List<Map<String, Object>> rows,
            String idField,
            String field1,
            String field2,
            String field3,
            String field4,
            String field5,
            List<V3FixtureValidationError> errors
    ) {
        requireFields(label, rows, idField, new String[]{field1, field2, field3, field4, field5}, errors);
    }

    private void requireFields(
            String label,
            List<Map<String, Object>> rows,
            String idField,
            String field1,
            String field2,
            String field3,
            String field4,
            String field5,
            String field6,
            List<V3FixtureValidationError> errors
    ) {
        requireFields(label, rows, idField, new String[]{field1, field2, field3, field4, field5, field6}, errors);
    }

    private void requireFields(
            String label,
            List<Map<String, Object>> rows,
            String idField,
            String field1,
            String field2,
            String field3,
            String field4,
            String field5,
            String field6,
            String field7,
            String field8,
            String field9,
            String field10,
            String field11,
            String field12,
            List<V3FixtureValidationError> errors
    ) {
        requireFields(label, rows, idField, new String[]{field1, field2, field3, field4, field5, field6, field7, field8,
                field9, field10, field11, field12}, errors);
    }

    private void requireFields(
            String label,
            List<Map<String, Object>> rows,
            String idField,
            String[] fields,
            List<V3FixtureValidationError> errors
    ) {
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

    private void validateCustomers(
            List<Map<String, Object>> rows,
            Map<String, Map<String, Object>> slaPolicies,
            List<V3FixtureValidationError> errors
    ) {
        for (Map<String, Object> customer : rows) {
            requireReference("SLA", string(customer, "defaultSlaPolicyId"), "customer", string(customer, "customerId"),
                    slaPolicies, errors);
        }
    }

    private void validateSlaPolicies(
            List<Map<String, Object>> rows,
            Map<String, Map<String, Object>> customers,
            List<V3FixtureValidationError> errors
    ) {
        for (Map<String, Object> sla : rows) {
            requireReference("customer", string(sla, "customerId"), "SLA policy", string(sla, "slaPolicyId"),
                    customers, errors);
        }
    }

    private void validateWarehouses(
            List<Map<String, Object>> rows,
            Map<String, Map<String, Object>> facilities,
            List<V3FixtureValidationError> errors
    ) {
        for (Map<String, Object> warehouse : rows) {
            requireReference("facility", string(warehouse, "facilityId"), "warehouse", string(warehouse, "warehouseId"),
                    facilities, errors);
        }
    }

    private void validateLanes(
            List<Map<String, Object>> rows,
            Map<String, Map<String, Object>> facilities,
            Map<String, Map<String, Object>> carriers,
            List<V3FixtureValidationError> errors
    ) {
        for (Map<String, Object> lane : rows) {
            String laneId = string(lane, "laneId");
            requireReference("origin facility", string(lane, "originFacilityId"), "lane", laneId, facilities, errors);
            requireReference("destination facility", string(lane, "destinationFacilityId"), "lane", laneId, facilities, errors);
            requireReference("carrier", string(lane, "defaultCarrierId"), "lane", laneId, carriers, errors);
            for (String facilityId : stringList(lane, "handoffFacilityIds")) {
                requireReference("handoff facility", facilityId, "lane", laneId, facilities, errors);
            }
        }
    }

    private void validateShipments(
            List<Map<String, Object>> rows,
            Map<String, Map<String, Object>> customers,
            Map<String, Map<String, Object>> slaPolicies,
            Map<String, Map<String, Object>> commodities,
            Map<String, Map<String, Object>> lanes,
            Map<String, Map<String, Object>> carriers,
            Map<String, Map<String, Object>> facilities,
            List<V3FixtureValidationError> errors
    ) {
        for (Map<String, Object> shipment : rows) {
            String shipmentId = string(shipment, "shipmentId");
            String customerId = string(shipment, "customerId");
            String slaPolicyId = string(shipment, "slaPolicyId");
            String laneId = string(shipment, "laneId");
            requireReference("customer", customerId, "shipment", shipmentId, customers, errors);
            requireReference("SLA", slaPolicyId, "shipment", shipmentId, slaPolicies, errors);
            requireReference("lane", laneId, "shipment", shipmentId, lanes, errors);
            requireReference("carrier", string(shipment, "carrierId"), "shipment", shipmentId, carriers, errors);
            requireReference("origin facility", string(shipment, "originFacilityId"), "shipment", shipmentId, facilities, errors);
            requireReference("destination facility", string(shipment, "destinationFacilityId"), "shipment", shipmentId,
                    facilities, errors);
            for (String commodityId : stringList(shipment, "commodityIds")) {
                requireReference("commodity", commodityId, "shipment", shipmentId, commodities, errors);
            }
            Map<String, Object> sla = slaPolicies.get(slaPolicyId);
            if (sla != null && customerId != null && !customerId.equals(string(sla, "customerId"))) {
                errors.add(error("invalid_relationship", "SLA " + slaPolicyId + " referenced by shipment " + shipmentId
                        + " belongs to customer " + string(sla, "customerId") + ", not " + customerId));
            }
            Map<String, Object> lane = lanes.get(laneId);
            if (lane != null) {
                compareRelationship("origin facility", string(shipment, "originFacilityId"), "shipment", shipmentId,
                        "lane", laneId, string(lane, "originFacilityId"), errors);
                compareRelationship("destination facility", string(shipment, "destinationFacilityId"), "shipment", shipmentId,
                        "lane", laneId, string(lane, "destinationFacilityId"), errors);
            }
        }
    }

    private void validateIncidents(
            List<Map<String, Object>> rows,
            Map<String, Map<String, Object>> customers,
            Map<String, Map<String, Object>> shipments,
            Map<String, Map<String, Object>> lanes,
            Map<String, Map<String, Object>> facilities,
            Map<String, Map<String, Object>> carriers,
            Map<String, Map<String, Object>> slaPolicies,
            List<V3FixtureValidationError> errors
    ) {
        for (Map<String, Object> incident : rows) {
            String incidentId = string(incident, "incidentId");
            requireReference("customer", string(incident, "customerId"), "incident", incidentId, customers, errors);
            requireReference("shipment", string(incident, "shipmentId"), "incident", incidentId, shipments, errors);
            requireReference("lane", string(incident, "laneId"), "incident", incidentId, lanes, errors);
            requireReference("facility", string(incident, "facilityId"), "incident", incidentId, facilities, errors);
            requireReference("carrier", string(incident, "carrierId"), "incident", incidentId, carriers, errors);
            requireReference("SLA", string(incident, "slaPolicyId"), "incident", incidentId, slaPolicies, errors);

            Map<String, Object> shipment = shipments.get(string(incident, "shipmentId"));
            if (shipment != null) {
                compareRelationship("customer", string(incident, "customerId"), "incident", incidentId, "shipment",
                        string(shipment, "shipmentId"), string(shipment, "customerId"), errors);
                compareRelationship("lane", string(incident, "laneId"), "incident", incidentId, "shipment",
                        string(shipment, "shipmentId"), string(shipment, "laneId"), errors);
                compareRelationship("carrier", string(incident, "carrierId"), "incident", incidentId, "shipment",
                        string(shipment, "shipmentId"), string(shipment, "carrierId"), errors);
                compareRelationship("SLA", string(incident, "slaPolicyId"), "incident", incidentId, "shipment",
                        string(shipment, "shipmentId"), string(shipment, "slaPolicyId"), errors);
            }
        }
    }

    private void validateReplayRuns(
            List<Map<String, Object>> rows,
            Map<String, Map<String, Object>> incidents,
            List<V3FixtureValidationError> errors
    ) {
        for (Map<String, Object> replayRun : rows) {
            requireReference("incident", string(replayRun, "incidentId"), "replay run",
                    string(replayRun, "replayRunId"), incidents, errors);
        }
    }

    private void validateOrphans(
            V3DomainFixtureSet fixtures,
            Map<String, Map<String, Object>> customers,
            Map<String, Map<String, Object>> slaPolicies,
            Map<String, Map<String, Object>> commodities,
            Map<String, Map<String, Object>> facilities,
            Map<String, Map<String, Object>> warehouses,
            Map<String, Map<String, Object>> carriers,
            Map<String, Map<String, Object>> lanes,
            Map<String, Map<String, Object>> shipments,
            Map<String, Map<String, Object>> incidents,
            Map<String, Map<String, Object>> replayRuns,
            List<V3FixtureValidationError> errors
    ) {
        Set<String> shipmentCustomers = collect(fixtures.shipments(), "customerId");
        Set<String> shipmentSlas = collect(fixtures.shipments(), "slaPolicyId");
        Set<String> customerSlas = collect(fixtures.customers(), "defaultSlaPolicyId");
        Set<String> shipmentCommodities = fixtures.shipments().stream()
                .flatMap(row -> stringList(row, "commodityIds").stream())
                .collect(Collectors.toSet());
        Set<String> warehouseFacilities = collect(fixtures.warehouses(), "facilityId");
        Set<String> laneFacilities = new HashSet<>();
        for (Map<String, Object> lane : fixtures.transportLanes()) {
            addIfPresent(laneFacilities, string(lane, "originFacilityId"));
            addIfPresent(laneFacilities, string(lane, "destinationFacilityId"));
            laneFacilities.addAll(stringList(lane, "handoffFacilityIds"));
        }
        Set<String> shipmentFacilities = new HashSet<>();
        for (Map<String, Object> shipment : fixtures.shipments()) {
            addIfPresent(shipmentFacilities, string(shipment, "originFacilityId"));
            addIfPresent(shipmentFacilities, string(shipment, "destinationFacilityId"));
        }
        Set<String> incidentFacilities = collect(fixtures.incidents(), "facilityId");
        Set<String> laneCarriers = collect(fixtures.transportLanes(), "defaultCarrierId");
        Set<String> shipmentCarriers = collect(fixtures.shipments(), "carrierId");
        Set<String> incidentCarriers = collect(fixtures.incidents(), "carrierId");
        Set<String> shipmentLanes = collect(fixtures.shipments(), "laneId");
        Set<String> incidentLanes = collect(fixtures.incidents(), "laneId");
        Set<String> replayIncidents = collect(fixtures.replayRuns(), "incidentId");

        flagUnreferenced("customer", customers.keySet(), shipmentCustomers, errors);
        flagUnreferenced("SLA policy", slaPolicies.keySet(), union(shipmentSlas, customerSlas), errors);
        flagUnreferenced("commodity", commodities.keySet(), shipmentCommodities, errors);
        flagUnreferenced("facility", facilities.keySet(),
                union(warehouseFacilities, laneFacilities, shipmentFacilities, incidentFacilities), errors);
        flagUnreferenced("carrier", carriers.keySet(), union(laneCarriers, shipmentCarriers, incidentCarriers), errors);
        flagUnreferenced("transport lane", lanes.keySet(), union(shipmentLanes, incidentLanes), errors);
        flagUnreferenced("incident", incidents.keySet(), replayIncidents, errors);

        if (warehouses.isEmpty() && !facilities.isEmpty()) {
            errors.add(error("orphan_entity", "No warehouses are linked to the V3 fixture facilities"));
        }
        if (replayRuns.isEmpty() && !incidents.isEmpty()) {
            errors.add(error("orphan_entity", "No replay runs are linked to the V3 fixture incidents"));
        }
    }

    private void requireReference(
            String referencedLabel,
            String referencedId,
            String ownerLabel,
            String ownerId,
            Map<String, Map<String, Object>> available,
            List<V3FixtureValidationError> errors
    ) {
        if (referencedId == null || referencedId.isBlank()) {
            return;
        }
        if (!available.containsKey(referencedId)) {
            errors.add(error("missing_reference", "Missing " + referencedLabel + ": " + referencedId
                    + " referenced by " + ownerLabel + " " + ownerId));
        }
    }

    private void compareRelationship(
            String label,
            String actual,
            String ownerLabel,
            String ownerId,
            String relatedLabel,
            String relatedId,
            String expected,
            List<V3FixtureValidationError> errors
    ) {
        if (actual != null && expected != null && !actual.equals(expected)) {
            errors.add(error("invalid_relationship", "Invalid " + label + ": " + actual + " on " + ownerLabel + " "
                    + ownerId + " does not match " + expected + " on " + relatedLabel + " " + relatedId));
        }
    }

    private void flagUnreferenced(
            String label,
            Set<String> all,
            Set<String> referenced,
            List<V3FixtureValidationError> errors
    ) {
        for (String id : all) {
            if (!referenced.contains(id)) {
                errors.add(error("orphan_entity", "Orphan " + label + ": " + id + " is not referenced by any supported fixture relationship"));
            }
        }
    }

    private Set<String> collect(List<Map<String, Object>> rows, String field) {
        return rows.stream()
                .map(row -> string(row, field))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    @SafeVarargs
    private Set<String> union(Set<String>... sets) {
        Set<String> combined = new HashSet<>();
        for (Set<String> set : sets) {
            combined.addAll(set);
        }
        return combined;
    }

    private void addIfPresent(Set<String> values, String value) {
        if (value != null) {
            values.add(value);
        }
    }

    private String string(Map<String, Object> row, String field) {
        Object value = row.get(field);
        if (value == null) {
            return null;
        }
        String text = value.toString();
        return text.isBlank() ? null : text;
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

    private V3FixtureValidationError error(String code, String message) {
        return new V3FixtureValidationError(code, message);
    }
}
