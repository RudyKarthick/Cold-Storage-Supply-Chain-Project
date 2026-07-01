package com.cco.ontology.domain.service;

import com.cco.ontology.config.BusinessRuleConfig;
import com.cco.ontology.config.BusinessRuleProperties;
import com.cco.ontology.domain.model.CustomerPriority;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.PropertiesPropertySource;
import org.springframework.core.io.ClassPathResource;

import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BusinessRuleLookupServiceTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(BusinessRuleConfig.class, BusinessRuleLookupService.class)
            .withInitializer(context -> addYamlProperties(
                    context.getEnvironment().getPropertySources(),
                    "facilities.yml",
                    "lanes.yml",
                    "customers.yml",
                    "sla-policies.yml"));

    @Test
    void loadsBusinessRuleConfigFiles() {
        contextRunner.run(context -> {
            var service = context.getBean(BusinessRuleLookupService.class);

            assertThat(service.facilities()).extracting("facilityId").contains("fac-sfo-cold-1");
            assertThat(service.warehouses()).extracting("warehouseId").contains("wh-sfo-chilled");
            assertThat(service.lanes()).extracting("laneId").contains("lane-sfo-lax");
            assertThat(service.customers()).extracting("customerId").contains("customer-hospital-1");
            assertThat(service.slaPolicies()).extracting("policyId").contains("sla-pharma-critical");
        });
    }

    @Test
    void looksUpCustomerPriorityAndSla() {
        var service = new BusinessRuleLookupService(validProperties());

        assertThat(service.customerPriority("customer-hospital-1")).contains(CustomerPriority.CRITICAL);
        assertThat(service.slaPolicyForCustomer("customer-hospital-1"))
                .isPresent()
                .get()
                .extracting("policyId")
                .isEqualTo("sla-pharma-critical");
    }

    @Test
    void looksUpLaneAndFacilityMetadata() {
        var service = new BusinessRuleLookupService(validProperties());

        assertThat(service.facility("fac-sfo-cold-1")).isPresent();
        assertThat(service.warehouse("wh-sfo-chilled")).isPresent();
        assertThat(service.lane("lane-sfo-lax"))
                .isPresent()
                .get()
                .extracting("plannedDurationHours")
                .isEqualTo(9.5);
    }

    @Test
    void missingEntityReturnsEmptyLookup() {
        var service = new BusinessRuleLookupService(validProperties());

        assertThat(service.facility("missing")).isEmpty();
        assertThat(service.customerPriority("missing")).isEmpty();
        assertThat(service.slaPolicyForCustomer("missing")).isEmpty();
    }

    @Test
    void invalidConfigurationFailsFast() {
        var properties = validProperties();
        properties.setLanes(Map.of("lane-broken", new BusinessRuleProperties.TransportLaneEntry(
                "fac-sfo-cold-1", "missing-facility", "carrier-west-1", "TRUCK", 4.0)));

        assertThatThrownBy(() -> new BusinessRuleLookupService(properties))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("unknown destination facility");
    }

    private static BusinessRuleProperties validProperties() {
        var properties = new BusinessRuleProperties();
        properties.setFacilities(Map.of(
                "fac-sfo-cold-1", new BusinessRuleProperties.FacilityEntry(
                        "San Francisco Cold Hub", "WAREHOUSE", "San Francisco", "US", "America/Los_Angeles"),
                "fac-lax-crossdock-1", new BusinessRuleProperties.FacilityEntry(
                        "Los Angeles Cross Dock", "CROSS_DOCK", "Los Angeles", "US", "America/Los_Angeles")));
        properties.setWarehouses(Map.of(
                "wh-sfo-chilled", new BusinessRuleProperties.WarehouseEntry(
                        "SFO Chilled Zone", "fac-sfo-cold-1", "CHILLED")));
        properties.setLanes(Map.of(
                "lane-sfo-lax", new BusinessRuleProperties.TransportLaneEntry(
                        "fac-sfo-cold-1", "fac-lax-crossdock-1", "carrier-west-1", "TRUCK", 9.5)));
        properties.setSlaPolicies(Map.of(
                "sla-pharma-critical", new BusinessRuleProperties.SlaPolicyEntry(
                        "Critical Pharma SLA", 24.0, 5, true)));
        properties.setCustomers(Map.of(
                "customer-hospital-1", new BusinessRuleProperties.CustomerEntry(
                        "Bay Area Hospital Network", CustomerPriority.CRITICAL, "sla-pharma-critical")));
        return properties;
    }

    private static void addYamlProperties(org.springframework.core.env.MutablePropertySources sources,
                                          String... resourceNames) {
        for (String resourceName : resourceNames) {
            YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
            factory.setResources(new ClassPathResource(resourceName));
            Properties properties = factory.getObject();
            sources.addLast(new PropertiesPropertySource(resourceName, properties == null ? new Properties() : properties));
        }
    }
}
