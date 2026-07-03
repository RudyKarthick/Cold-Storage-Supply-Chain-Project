package com.cco.ontology.domain.service;

import com.cco.ontology.fixture.V3DigitalTwinFixtureLoader;
import com.cco.ontology.fixture.V3DigitalTwinFixtureSet;
import com.cco.ontology.fixture.V3DigitalTwinFixtureValidator;
import com.cco.ontology.fixture.V3DigitalTwinGraph;
import com.cco.ontology.fixture.V3DigitalTwinGraphLoader;
import com.cco.ontology.fixture.V3DomainFixtureLoader;
import com.cco.ontology.fixture.V3DomainFixtureSet;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class V3DigitalTwinService {
    private static final Logger log = LoggerFactory.getLogger(V3DigitalTwinService.class);
    private static final String DOMAIN_FIXTURE_CLASSPATH = "v3-fixtures";
    private static final String TWIN_FIXTURE_CLASSPATH = "v3-digital-twin-fixtures";

    private final V3DigitalTwinGraph graph;
    private final String loadError;

    public V3DigitalTwinService() {
        V3DigitalTwinGraph loadedGraph = null;
        String error = null;
        try {
            ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
            V3DomainFixtureSet domainFixtures = new V3DomainFixtureLoader()
                    .loadFromClasspath(DOMAIN_FIXTURE_CLASSPATH, classLoader);
            V3DigitalTwinFixtureSet twinFixtures = new V3DigitalTwinFixtureLoader()
                    .loadFromClasspath(TWIN_FIXTURE_CLASSPATH, classLoader);
            loadedGraph = new V3DigitalTwinGraphLoader(new V3DigitalTwinFixtureValidator())
                    .loadValidated(twinFixtures, domainFixtures);
            log.info("Loaded V3 fixture-backed digital twin graph from classpath:{}; productionData=false",
                    TWIN_FIXTURE_CLASSPATH);
        } catch (RuntimeException ex) {
            error = "V3 fixture-backed digital twin graph unavailable: " + ex.getMessage();
            log.error("Failed to load V3 fixture-backed digital twin graph. Endpoints will return unavailable.", ex);
        }
        this.graph = loadedGraph;
        this.loadError = error;
    }

    public V3DigitalTwinService(V3DigitalTwinGraph graph) {
        this.graph = graph;
        this.loadError = null;
    }

    public boolean available() {
        return graph != null;
    }

    public String loadError() {
        return loadError;
    }

    public Optional<Map<String, Object>> getShipmentTwin(String shipmentId) {
        return available() ? graph.getShipmentTwin(shipmentId) : Optional.empty();
    }

    public Optional<Map<String, Object>> getShipmentTimeline(String shipmentId) {
        return available() ? graph.getShipmentTimeline(shipmentId) : Optional.empty();
    }

    public Optional<Map<String, Object>> getLaneTwin(String laneId) {
        return available() ? graph.getLaneTwin(laneId) : Optional.empty();
    }

    public Optional<Map<String, Object>> getReplaySnapshot(String replaySnapshotId) {
        return available() ? graph.getReplaySnapshot(replaySnapshotId) : Optional.empty();
    }
}
