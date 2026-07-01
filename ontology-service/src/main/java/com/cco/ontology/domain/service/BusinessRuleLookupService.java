package com.cco.ontology.domain.service;

import com.cco.ontology.config.BusinessRuleProperties;
import com.cco.ontology.domain.model.Customer;
import com.cco.ontology.domain.model.CustomerPriority;
import com.cco.ontology.domain.model.Facility;
import com.cco.ontology.domain.model.SlaPolicy;
import com.cco.ontology.domain.model.TransportLane;
import com.cco.ontology.domain.model.Warehouse;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class BusinessRuleLookupService {

    private final BusinessRuleProperties properties;

    public BusinessRuleLookupService(BusinessRuleProperties properties) {
        this.properties = properties;
        validate();
    }

    public List<Facility> facilities() {
        return properties.getFacilities().entrySet().stream()
                .map(entry -> entry.getValue().toDomain(entry.getKey()))
                .toList();
    }

    public Optional<Facility> facility(String facilityId) {
        return Optional.ofNullable(properties.getFacilities().get(facilityId))
                .map(entry -> entry.toDomain(facilityId));
    }

    public List<Warehouse> warehouses() {
        return properties.getWarehouses().entrySet().stream()
                .map(entry -> entry.getValue().toDomain(entry.getKey()))
                .toList();
    }

    public Optional<Warehouse> warehouse(String warehouseId) {
        return Optional.ofNullable(properties.getWarehouses().get(warehouseId))
                .map(entry -> entry.toDomain(warehouseId));
    }

    public List<TransportLane> lanes() {
        return properties.getLanes().entrySet().stream()
                .map(entry -> entry.getValue().toDomain(entry.getKey()))
                .toList();
    }

    public Optional<TransportLane> lane(String laneId) {
        return Optional.ofNullable(properties.getLanes().get(laneId))
                .map(entry -> entry.toDomain(laneId));
    }

    public List<Customer> customers() {
        return properties.getCustomers().entrySet().stream()
                .map(entry -> entry.getValue().toDomain(entry.getKey()))
                .toList();
    }

    public Optional<Customer> customer(String customerId) {
        return Optional.ofNullable(properties.getCustomers().get(customerId))
                .map(entry -> entry.toDomain(customerId));
    }

    public Optional<CustomerPriority> customerPriority(String customerId) {
        return customer(customerId).map(Customer::priority);
    }

    public List<SlaPolicy> slaPolicies() {
        return properties.getSlaPolicies().entrySet().stream()
                .map(entry -> entry.getValue().toDomain(entry.getKey()))
                .toList();
    }

    public Optional<SlaPolicy> slaPolicy(String policyId) {
        return Optional.ofNullable(properties.getSlaPolicies().get(policyId))
                .map(entry -> entry.toDomain(policyId));
    }

    public Optional<SlaPolicy> slaPolicyForCustomer(String customerId) {
        return customer(customerId).flatMap(customer -> slaPolicy(customer.slaPolicyId()));
    }

    private void validate() {
        properties.getWarehouses().forEach((warehouseId, warehouse) -> {
            requirePresent(properties.getFacilities().containsKey(warehouse.facilityId()),
                    "Warehouse %s references unknown facility %s".formatted(warehouseId, warehouse.facilityId()));
            requireText(warehouse.temperatureZone(), "Warehouse %s must define temperatureZone".formatted(warehouseId));
        });
        properties.getLanes().forEach((laneId, lane) -> {
            requirePresent(properties.getFacilities().containsKey(lane.originFacilityId()),
                    "Lane %s references unknown origin facility %s".formatted(laneId, lane.originFacilityId()));
            requirePresent(properties.getFacilities().containsKey(lane.destinationFacilityId()),
                    "Lane %s references unknown destination facility %s".formatted(laneId, lane.destinationFacilityId()));
            requireText(lane.mode(), "Lane %s must define mode".formatted(laneId));
            requirePresent(lane.plannedDurationHours() > 0.0,
                    "Lane %s plannedDurationHours must be positive".formatted(laneId));
        });
        properties.getCustomers().forEach((customerId, customer) -> {
            requirePresent(customer.priority() != null, "Customer %s must define priority".formatted(customerId));
            requirePresent(properties.getSlaPolicies().containsKey(customer.slaPolicyId()),
                    "Customer %s references unknown SLA policy %s".formatted(customerId, customer.slaPolicyId()));
        });
        properties.getSlaPolicies().forEach((policyId, policy) -> {
            requirePresent(policy.maxTransitHours() > 0.0,
                    "SLA policy %s maxTransitHours must be positive".formatted(policyId));
            requirePresent(policy.maxTemperatureExcursionMinutes() >= 0,
                    "SLA policy %s maxTemperatureExcursionMinutes cannot be negative".formatted(policyId));
        });
    }

    private static void requireText(String value, String message) {
        requirePresent(value != null && !value.isBlank(), message);
    }

    private static void requirePresent(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}
