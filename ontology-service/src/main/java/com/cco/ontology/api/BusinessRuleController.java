package com.cco.ontology.api;

import com.cco.ontology.api.dto.CustomerPriorityView;
import com.cco.ontology.domain.model.Customer;
import com.cco.ontology.domain.model.Facility;
import com.cco.ontology.domain.model.SlaPolicy;
import com.cco.ontology.domain.model.TransportLane;
import com.cco.ontology.domain.model.Warehouse;
import com.cco.ontology.domain.service.BusinessRuleLookupService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/business-rules")
public class BusinessRuleController {

    private final BusinessRuleLookupService lookupService;

    public BusinessRuleController(BusinessRuleLookupService lookupService) {
        this.lookupService = lookupService;
    }

    @GetMapping("/facilities")
    public List<Facility> facilities() {
        return lookupService.facilities();
    }

    @GetMapping("/facilities/{facilityId}")
    public ResponseEntity<Facility> facility(@PathVariable String facilityId) {
        return lookupService.facility(facilityId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/warehouses")
    public List<Warehouse> warehouses() {
        return lookupService.warehouses();
    }

    @GetMapping("/warehouses/{warehouseId}")
    public ResponseEntity<Warehouse> warehouse(@PathVariable String warehouseId) {
        return lookupService.warehouse(warehouseId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/lanes")
    public List<TransportLane> lanes() {
        return lookupService.lanes();
    }

    @GetMapping("/lanes/{laneId}")
    public ResponseEntity<TransportLane> lane(@PathVariable String laneId) {
        return lookupService.lane(laneId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/customers")
    public List<Customer> customers() {
        return lookupService.customers();
    }

    @GetMapping("/customers/{customerId}")
    public ResponseEntity<Customer> customer(@PathVariable String customerId) {
        return lookupService.customer(customerId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/customers/{customerId}/priority")
    public ResponseEntity<CustomerPriorityView> customerPriority(@PathVariable String customerId) {
        return lookupService.customerPriority(customerId)
                .map(priority -> ResponseEntity.ok(new CustomerPriorityView(customerId, priority)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/customers/{customerId}/sla-policy")
    public ResponseEntity<SlaPolicy> customerSlaPolicy(@PathVariable String customerId) {
        return lookupService.slaPolicyForCustomer(customerId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/sla-policies")
    public List<SlaPolicy> slaPolicies() {
        return lookupService.slaPolicies();
    }

    @GetMapping("/sla-policies/{policyId}")
    public ResponseEntity<SlaPolicy> slaPolicy(@PathVariable String policyId) {
        return lookupService.slaPolicy(policyId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
