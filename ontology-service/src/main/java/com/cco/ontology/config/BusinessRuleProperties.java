package com.cco.ontology.config;

import com.cco.ontology.domain.model.Customer;
import com.cco.ontology.domain.model.CustomerPriority;
import com.cco.ontology.domain.model.Facility;
import com.cco.ontology.domain.model.SlaPolicy;
import com.cco.ontology.domain.model.TransportLane;
import com.cco.ontology.domain.model.Warehouse;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@ConfigurationProperties(prefix = "cco.business-rules")
public class BusinessRuleProperties {

    private Map<String, FacilityEntry> facilities = Map.of();
    private Map<String, WarehouseEntry> warehouses = Map.of();
    private Map<String, TransportLaneEntry> lanes = Map.of();
    private Map<String, CustomerEntry> customers = Map.of();
    private Map<String, SlaPolicyEntry> slaPolicies = Map.of();

    public Map<String, FacilityEntry> getFacilities() {
        return facilities;
    }

    public void setFacilities(Map<String, FacilityEntry> facilities) {
        this.facilities = facilities == null ? Map.of() : Map.copyOf(facilities);
    }

    public Map<String, WarehouseEntry> getWarehouses() {
        return warehouses;
    }

    public void setWarehouses(Map<String, WarehouseEntry> warehouses) {
        this.warehouses = warehouses == null ? Map.of() : Map.copyOf(warehouses);
    }

    public Map<String, TransportLaneEntry> getLanes() {
        return lanes;
    }

    public void setLanes(Map<String, TransportLaneEntry> lanes) {
        this.lanes = lanes == null ? Map.of() : Map.copyOf(lanes);
    }

    public Map<String, CustomerEntry> getCustomers() {
        return customers;
    }

    public void setCustomers(Map<String, CustomerEntry> customers) {
        this.customers = customers == null ? Map.of() : Map.copyOf(customers);
    }

    public Map<String, SlaPolicyEntry> getSlaPolicies() {
        return slaPolicies;
    }

    public void setSlaPolicies(Map<String, SlaPolicyEntry> slaPolicies) {
        this.slaPolicies = slaPolicies == null ? Map.of() : Map.copyOf(slaPolicies);
    }

    public record FacilityEntry(String name, String facilityType, String city, String country, String timezone) {
        public Facility toDomain(String facilityId) {
            return new Facility(facilityId, name, facilityType, city, country, timezone);
        }
    }

    public record WarehouseEntry(String name, String facilityId, String temperatureZone) {
        public Warehouse toDomain(String warehouseId) {
            return new Warehouse(warehouseId, name, facilityId, temperatureZone);
        }
    }

    public record TransportLaneEntry(String originFacilityId, String destinationFacilityId, String carrierId,
                                     String mode, double plannedDurationHours) {
        public TransportLane toDomain(String laneId) {
            return new TransportLane(laneId, originFacilityId, destinationFacilityId, carrierId, mode,
                    plannedDurationHours);
        }
    }

    public record CustomerEntry(String name, CustomerPriority priority, String slaPolicyId) {
        public Customer toDomain(String customerId) {
            return new Customer(customerId, name, priority, slaPolicyId);
        }
    }

    public record SlaPolicyEntry(String name, double maxTransitHours, int maxTemperatureExcursionMinutes,
                                 boolean humanReviewRequired) {
        public SlaPolicy toDomain(String policyId) {
            return new SlaPolicy(policyId, name, maxTransitHours, maxTemperatureExcursionMinutes,
                    humanReviewRequired);
        }
    }
}
