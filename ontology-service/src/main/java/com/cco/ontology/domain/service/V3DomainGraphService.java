package com.cco.ontology.domain.service;

import com.cco.ontology.fixture.V3CustomerImpact;
import com.cco.ontology.fixture.V3DomainFixtureLoader;
import com.cco.ontology.fixture.V3DomainFixtureSet;
import com.cco.ontology.fixture.V3DomainFixtureValidator;
import com.cco.ontology.fixture.V3DomainGraph;
import com.cco.ontology.fixture.V3DomainGraphLoader;
import com.cco.ontology.fixture.V3FixtureSourceMetadata;
import com.cco.ontology.fixture.V3IncidentTimeline;
import com.cco.ontology.fixture.V3ReplayLinkedIncidentContext;
import com.cco.ontology.fixture.V3ShipmentContext;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class V3DomainGraphService {
    private static final Logger log = LoggerFactory.getLogger(V3DomainGraphService.class);
    private static final String FIXTURE_CLASSPATH = "v3-fixtures";

    private final V3DomainGraph graph;
    private final String loadError;

    public V3DomainGraphService() {
        V3DomainGraph loadedGraph = null;
        String error = null;
        try {
            V3DomainFixtureSet fixtures = new V3DomainFixtureLoader()
                    .loadFromClasspath(FIXTURE_CLASSPATH, Thread.currentThread().getContextClassLoader());
            loadedGraph = new V3DomainGraphLoader(new V3DomainFixtureValidator())
                    .loadValidated(fixtures, V3FixtureSourceMetadata.docsFixtures());
            log.info("Loaded V3 fixture-backed domain graph from classpath:{}; productionData=false", FIXTURE_CLASSPATH);
        } catch (RuntimeException ex) {
            error = "V3 fixture-backed domain graph unavailable: " + ex.getMessage();
            log.error("Failed to load V3 fixture-backed domain graph. Endpoints will return a safe unavailable response.", ex);
        }
        this.graph = loadedGraph;
        this.loadError = error;
    }

    public V3DomainGraphService(V3DomainGraph graph) {
        this.graph = graph;
        this.loadError = null;
    }

    public boolean available() {
        return graph != null;
    }

    public String loadError() {
        return loadError;
    }

    public Optional<V3ShipmentContext> getShipmentContext(String shipmentId) {
        return available() ? graph.getShipmentContext(shipmentId) : Optional.empty();
    }

    public Optional<V3CustomerImpact> getCustomerImpact(String customerId) {
        return available() ? graph.getCustomerImpact(customerId) : Optional.empty();
    }

    public Optional<V3IncidentTimeline> getIncidentTimeline(String incidentId) {
        return available() ? graph.getIncidentTimeline(incidentId) : Optional.empty();
    }

    public Optional<V3ReplayLinkedIncidentContext> getReplayLinkedIncidentContext(String replayRunId) {
        return available() ? graph.getReplayLinkedIncidentContext(replayRunId) : Optional.empty();
    }
}
