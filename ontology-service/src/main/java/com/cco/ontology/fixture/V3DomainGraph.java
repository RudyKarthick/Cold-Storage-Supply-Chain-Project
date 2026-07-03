package com.cco.ontology.fixture;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class V3DomainGraph {
    private final Map<String, Map<String, Object>> customers;
    private final Map<String, Map<String, Object>> shipments;
    private final Map<String, Map<String, Object>> commodities;
    private final Map<String, Map<String, Object>> slaPolicies;
    private final Map<String, Map<String, Object>> lanes;
    private final Map<String, Map<String, Object>> facilities;
    private final Map<String, Map<String, Object>> warehouses;
    private final Map<String, Map<String, Object>> carriers;
    private final Map<String, Map<String, Object>> incidents;
    private final Map<String, Map<String, Object>> replayRuns;
    private final V3FixtureSourceMetadata source;

    private V3DomainGraph(
            Map<String, Map<String, Object>> customers,
            Map<String, Map<String, Object>> shipments,
            Map<String, Map<String, Object>> commodities,
            Map<String, Map<String, Object>> slaPolicies,
            Map<String, Map<String, Object>> lanes,
            Map<String, Map<String, Object>> facilities,
            Map<String, Map<String, Object>> warehouses,
            Map<String, Map<String, Object>> carriers,
            Map<String, Map<String, Object>> incidents,
            Map<String, Map<String, Object>> replayRuns,
            V3FixtureSourceMetadata source
    ) {
        this.customers = customers;
        this.shipments = shipments;
        this.commodities = commodities;
        this.slaPolicies = slaPolicies;
        this.lanes = lanes;
        this.facilities = facilities;
        this.warehouses = warehouses;
        this.carriers = carriers;
        this.incidents = incidents;
        this.replayRuns = replayRuns;
        this.source = source;
    }

    static V3DomainGraph from(V3DomainFixtureSet fixtures, V3FixtureSourceMetadata source) {
        return new V3DomainGraph(
                index(fixtures.customers(), "customerId"),
                index(fixtures.shipments(), "shipmentId"),
                index(fixtures.commodities(), "commodityId"),
                index(fixtures.slaPolicies(), "slaPolicyId"),
                index(fixtures.transportLanes(), "laneId"),
                index(fixtures.facilities(), "facilityId"),
                index(fixtures.warehouses(), "warehouseId"),
                index(fixtures.carriers(), "carrierId"),
                index(fixtures.incidents(), "incidentId"),
                index(fixtures.replayRuns(), "replayRunId"),
                source
        );
    }

    public Optional<Map<String, Object>> findCustomer(String customerId) {
        return Optional.ofNullable(customers.get(customerId));
    }

    public Optional<Map<String, Object>> findShipment(String shipmentId) {
        return Optional.ofNullable(shipments.get(shipmentId));
    }

    public Optional<Map<String, Object>> findCommodity(String commodityId) {
        return Optional.ofNullable(commodities.get(commodityId));
    }

    public Optional<Map<String, Object>> findSlaPolicy(String slaPolicyId) {
        return Optional.ofNullable(slaPolicies.get(slaPolicyId));
    }

    public Optional<Map<String, Object>> findLane(String laneId) {
        return Optional.ofNullable(lanes.get(laneId));
    }

    public Optional<Map<String, Object>> findFacility(String facilityId) {
        return Optional.ofNullable(facilities.get(facilityId));
    }

    public Optional<Map<String, Object>> findWarehouse(String warehouseId) {
        return Optional.ofNullable(warehouses.get(warehouseId));
    }

    public Optional<Map<String, Object>> findCarrier(String carrierId) {
        return Optional.ofNullable(carriers.get(carrierId));
    }

    public Optional<Map<String, Object>> findIncident(String incidentId) {
        return Optional.ofNullable(incidents.get(incidentId));
    }

    public Optional<Map<String, Object>> findReplayRun(String replayRunId) {
        return Optional.ofNullable(replayRuns.get(replayRunId));
    }

    public Optional<V3ShipmentContext> getShipmentContext(String shipmentId) {
        Map<String, Object> shipment = shipments.get(shipmentId);
        if (shipment == null) {
            return Optional.empty();
        }
        return Optional.of(assembleShipmentContext(shipment));
    }

    public Optional<V3CustomerImpact> getCustomerImpact(String customerId) {
        Map<String, Object> customer = customers.get(customerId);
        if (customer == null) {
            return Optional.empty();
        }
        List<V3UnresolvedReference> unresolved = new ArrayList<>();
        Map<String, Object> sla = resolve(slaPolicies, "defaultSlaPolicyId", string(customer, "defaultSlaPolicyId"), unresolved);
        List<Map<String, Object>> customerShipments = filter(shipments, row -> customerId.equals(string(row, "customerId")));
        List<Map<String, Object>> customerIncidents = filter(incidents, row -> customerId.equals(string(row, "customerId")));
        List<Map<String, Object>> openIncidents = customerIncidents.stream()
                .filter(row -> !"RESOLVED".equalsIgnoreCase(string(row, "status")))
                .toList();
        List<Map<String, Object>> affectedLanes = uniqueById(customerShipments.stream()
                .map(row -> lanes.get(string(row, "laneId")))
                .filter(Objects::nonNull)
                .toList(), "laneId");
        List<Map<String, Object>> affectedFacilities = uniqueById(customerShipments.stream()
                .flatMap(row -> List.of(
                        facilities.get(string(row, "originFacilityId")),
                        facilities.get(string(row, "destinationFacilityId"))
                ).stream())
                .filter(Objects::nonNull)
                .toList(), "facilityId");
        List<Map<String, Object>> affectedCarriers = uniqueById(customerShipments.stream()
                .map(row -> carriers.get(string(row, "carrierId")))
                .filter(Objects::nonNull)
                .toList(), "carrierId");
        Map<String, Integer> impactSummary = Map.of(
                "shipmentCount", customerShipments.size(),
                "openIncidentCount", openIncidents.size(),
                "criticalIncidentCount", (int) openIncidents.stream()
                        .filter(row -> "CRITICAL".equalsIgnoreCase(string(row, "severity")))
                        .count()
        );
        return Optional.of(new V3CustomerImpact(customerId, customer, sla, customerShipments, openIncidents, affectedLanes,
                affectedFacilities, affectedCarriers, impactSummary, List.copyOf(unresolved), source));
    }

    public Optional<V3IncidentTimeline> getIncidentTimeline(String incidentId) {
        Map<String, Object> incident = incidents.get(incidentId);
        if (incident == null) {
            return Optional.empty();
        }
        List<V3UnresolvedReference> unresolved = new ArrayList<>();
        Map<String, Object> shipment = resolve(shipments, "shipmentId", string(incident, "shipmentId"), unresolved);
        List<V3TimelineEntry> entries = new ArrayList<>();
        int sequence = 1;
        entries.add(new V3TimelineEntry(sequence++, "INCIDENT_OPENED", incidentId, string(incident, "openedAt"),
                string(incident, "title")));
        sequence = addReferenceEntries(entries, sequence, "ALERT_REFERENCE", incident, "alertRefs");
        sequence = addReferenceEntries(entries, sequence, "RISK_STATE_REFERENCE", incident, "riskStateRefs");
        sequence = addReferenceEntries(entries, sequence, "DECISION_REFERENCE", incident, "decisionRefs");
        sequence = addReferenceEntries(entries, sequence, "RECOMMENDATION_REFERENCE", incident, "recommendationRefs");
        sequence = addReferenceEntries(entries, sequence, "APPROVAL_REFERENCE", incident, "approvalRefs");
        sequence = addReferenceEntries(entries, sequence, "AUDIT_EVENT_REFERENCE", incident, "auditEventRefs");
        addReferenceEntries(entries, sequence, "REPLAY_RUN_REFERENCE", incident, "replayRunRefs");
        List<Map<String, Object>> linkedReplayRuns = filter(replayRuns, row -> incidentId.equals(string(row, "incidentId")));
        return Optional.of(new V3IncidentTimeline(incidentId, incident, shipment, List.copyOf(entries), linkedReplayRuns,
                List.copyOf(unresolved), source));
    }

    public Optional<V3ReplayLinkedIncidentContext> getReplayLinkedIncidentContext(String replayRunId) {
        Map<String, Object> replayRun = replayRuns.get(replayRunId);
        if (replayRun == null) {
            return Optional.empty();
        }
        List<V3UnresolvedReference> unresolved = new ArrayList<>();
        Map<String, Object> incident = resolve(incidents, "incidentId", string(replayRun, "incidentId"), unresolved);
        V3ShipmentContext shipmentContext = null;
        if (incident != null) {
            shipmentContext = getShipmentContext(string(incident, "shipmentId")).orElse(null);
            if (shipmentContext == null) {
                unresolved.add(new V3UnresolvedReference("shipmentId", string(incident, "shipmentId"), "shipment_not_found"));
            }
        }
        return Optional.of(new V3ReplayLinkedIncidentContext(replayRunId, replayRun, incident, shipmentContext, true,
                List.copyOf(unresolved), source));
    }

    private V3ShipmentContext assembleShipmentContext(Map<String, Object> shipment) {
        List<V3UnresolvedReference> unresolved = new ArrayList<>();
        Map<String, Object> customer = resolve(customers, "customerId", string(shipment, "customerId"), unresolved);
        Map<String, Object> sla = resolve(slaPolicies, "slaPolicyId", string(shipment, "slaPolicyId"), unresolved);
        Map<String, Object> lane = resolve(lanes, "laneId", string(shipment, "laneId"), unresolved);
        Map<String, Object> carrier = resolve(carriers, "carrierId", string(shipment, "carrierId"), unresolved);
        Map<String, Object> origin = resolve(facilities, "originFacilityId", string(shipment, "originFacilityId"), unresolved);
        Map<String, Object> destination = resolve(facilities, "destinationFacilityId", string(shipment, "destinationFacilityId"), unresolved);
        List<Map<String, Object>> linkedCommodities = stringList(shipment, "commodityIds").stream()
                .map(id -> resolve(commodities, "commodityId", id, unresolved))
                .filter(Objects::nonNull)
                .toList();
        String shipmentId = string(shipment, "shipmentId");
        List<Map<String, Object>> linkedIncidents = filter(incidents, row -> shipmentId.equals(string(row, "shipmentId")));
        Set<String> incidentIds = linkedIncidents.stream().map(row -> string(row, "incidentId")).collect(Collectors.toSet());
        List<Map<String, Object>> linkedReplayRuns = filter(replayRuns, row -> incidentIds.contains(string(row, "incidentId")));
        return new V3ShipmentContext(shipmentId, shipment, customer, sla, linkedCommodities, lane, carrier, origin, destination,
                stringList(shipment, "containerIds"), stringList(shipment, "deviceIds"), linkedIncidents, linkedReplayRuns,
                List.copyOf(unresolved), source);
    }

    private Map<String, Object> resolve(
            Map<String, Map<String, Object>> sourceMap,
            String field,
            String id,
            List<V3UnresolvedReference> unresolved
    ) {
        if (id == null || id.isBlank()) {
            unresolved.add(new V3UnresolvedReference(field, null, "missing_reference_value"));
            return null;
        }
        Map<String, Object> value = sourceMap.get(id);
        if (value == null) {
            unresolved.add(new V3UnresolvedReference(field, id, "not_found"));
        }
        return value;
    }

    private int addReferenceEntries(
            List<V3TimelineEntry> entries,
            int sequence,
            String type,
            Map<String, Object> row,
            String field
    ) {
        for (String id : stringList(row, field)) {
            entries.add(new V3TimelineEntry(sequence++, type, id, null, field + " -> " + id));
        }
        return sequence;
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

    private static Map<String, Map<String, Object>> index(List<Map<String, Object>> rows, String idField) {
        Map<String, Map<String, Object>> byId = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            byId.put(row.get(idField).toString(), Map.copyOf(row));
        }
        return Map.copyOf(byId);
    }

    private String string(Map<String, Object> row, String field) {
        if (row == null) {
            return null;
        }
        Object value = row.get(field);
        return value == null ? null : value.toString();
    }

    @SuppressWarnings("unchecked")
    private List<String> stringList(Map<String, Object> row, String field) {
        if (row == null) {
            return List.of();
        }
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
