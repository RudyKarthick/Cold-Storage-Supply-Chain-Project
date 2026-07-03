package com.cco.bff.service.context;

import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.cco.bff.clients.AgentClient;
import com.cco.bff.clients.OntologyClient;
import com.cco.bff.clients.RulClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.util.MultiValueMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CopilotContextIntelligenceEngineTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final RuleBasedIntentClassifier classifier = new RuleBasedIntentClassifier();

    @Test
    void classifiesSupportedIntentsWithoutAi() throws Exception {
        assertThat(classifier.classify(json("{\"query\":\"What shipment is critical?\",\"shipmentId\":\"shp-1\"}")))
                .isEqualTo(CopilotIntent.SHIPMENT_INQUIRY);
        assertThat(classifier.classify(json("{\"query\":\"Investigate this incident\",\"incidentId\":\"inc-1\"}")))
                .isEqualTo(CopilotIntent.INCIDENT_INVESTIGATION);
        assertThat(classifier.classify(json("{\"query\":\"Predict SLA breach probability\",\"predictionPayload\":{}}")))
                .isEqualTo(CopilotIntent.PREDICTION_REQUEST);
        assertThat(classifier.classify(json("{\"query\":\"Recommend next best action\",\"recommendationPayload\":{}}")))
                .isEqualTo(CopilotIntent.RECOMMENDATION_REQUEST);
        assertThat(classifier.classify(json("{\"query\":\"Replay this run\",\"replayRunId\":\"replay-1\"}")))
                .isEqualTo(CopilotIntent.REPLAY_ANALYSIS);
        assertThat(classifier.classify(json("{\"query\":\"What facility is involved?\",\"facilityId\":\"fac-1\"}")))
                .isEqualTo(CopilotIntent.FACILITY_INQUIRY);
        assertThat(classifier.classify(json("{\"query\":\"Which lane is disrupted?\",\"laneId\":\"lane-1\"}")))
                .isEqualTo(CopilotIntent.LANE_INQUIRY);
        assertThat(classifier.classify(json("{\"query\":\"What customer is affected?\",\"customerId\":\"cust-1\"}")))
                .isEqualTo(CopilotIntent.CUSTOMER_INQUIRY);
        assertThat(classifier.classify(json("{\"query\":\"What is cold chain risk?\"}")))
                .isEqualTo(CopilotIntent.GENERAL_KNOWLEDGE);
    }

    @Test
    void assemblesContextBundleAndPreservesFixtureMetadata() throws Exception {
        CopilotContextIntelligenceEngine engine = engine(new FakeOntologyClient(), new FakeRulClient(), new FakeAgentClient());

        ContextBundle bundle = engine.assemble(json("""
                {
                  "query": "Why is shipment shp-1 critical?",
                  "shipmentId": "shp-1",
                  "customerId": "cust-1",
                  "laneId": "lane-1",
                  "replayRunId": "replay-1",
                  "replaySnapshotId": "snap-1",
                  "predictionPayload": {"features": {"temperatureRollingMean": 8.1}},
                  "recommendationPayload": {"riskState": "CRITICAL"}
                }
                """));

        assertThat(bundle.intent()).isEqualTo(CopilotIntent.REPLAY_ANALYSIS);
        assertThat(bundle.knowledge().status()).isEqualTo(ContextStatus.AVAILABLE);
        assertThat(bundle.prediction().status()).isEqualTo(ContextStatus.AVAILABLE);
        assertThat(bundle.decision().status()).isEqualTo(ContextStatus.AVAILABLE);
        assertThat(bundle.domain().status()).isEqualTo(ContextStatus.AVAILABLE);
        assertThat(bundle.digitalTwin().status()).isEqualTo(ContextStatus.AVAILABLE);
        assertThat(bundle.replay().status()).isEqualTo(ContextStatus.AVAILABLE);
        assertThat(bundle.quality().hasFixtureBackedContext()).isTrue();
        assertThat(bundle.quality().hasProductionData()).isFalse();
        assertThat(bundle.quality().coverageScore()).isEqualTo(1.0);
        assertThat(bundle.quality().groundingReadiness()).isEqualTo(GroundingReadiness.READY);
        assertThat(bundle.warnings()).contains("fixture-backed reference data only");
        assertThat(bundle.metadata()).containsEntry("answerGenerationChanged", "false");
        assertThat(bundle.metadata()).containsEntry("llmOrchestration", "false");
    }

    @Test
    void reportsMissingContextAndLimitedGroundingReadiness() throws Exception {
        CopilotContextIntelligenceEngine engine = engine(new ThrowingOntologyClient(), new ThrowingRulClient(), new ThrowingAgentClient());

        ContextBundle bundle = engine.assemble(json("""
                {
                  "query": "Why is shipment shp-1 critical?",
                  "shipmentId": "shp-1",
                  "predictionPayload": {"features": {}},
                  "recommendationPayload": {"riskState": "CRITICAL"}
                }
                """));

        assertThat(bundle.prediction().status()).isEqualTo(ContextStatus.UNAVAILABLE);
        assertThat(bundle.decision().status()).isEqualTo(ContextStatus.UNAVAILABLE);
        assertThat(bundle.domain().status()).isEqualTo(ContextStatus.UNAVAILABLE);
        assertThat(bundle.digitalTwin().status()).isEqualTo(ContextStatus.UNAVAILABLE);
        assertThat(bundle.missingContext()).contains("prediction", "decision", "domain", "digitalTwin");
        assertThat(bundle.quality().coverageScore()).isLessThan(0.5);
        assertThat(bundle.quality().groundingReadiness()).isEqualTo(GroundingReadiness.LIMITED);
    }

    @Test
    void marksGroundingNotReadyWhenKnowledgeQueryMissing() throws Exception {
        CopilotContextIntelligenceEngine engine = engine(new FakeOntologyClient(), new FakeRulClient(), new FakeAgentClient());

        ContextBundle bundle = engine.assemble(json("{\"shipmentId\":\"shp-1\"}"));

        assertThat(bundle.knowledge().status()).isEqualTo(ContextStatus.UNAVAILABLE);
        assertThat(bundle.quality().groundingReadiness()).isEqualTo(GroundingReadiness.NOT_READY);
    }

    @Test
    void rejectsMalformedRequests() {
        CopilotContextIntelligenceEngine engine = engine(new FakeOntologyClient(), new FakeRulClient(), new FakeAgentClient());

        assertThatThrownBy(() -> engine.assemble(json("[]")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("JSON object");
    }

    @Test
    void rejectsExecutableRecommendationBundles() throws Exception {
        CopilotContextIntelligenceEngine engine = engine(new FakeOntologyClient(), new FakeRulClient(), new ExecutableAgentClient());

        assertThatThrownBy(() -> engine.assemble(json("""
                {
                  "query": "Recommend action",
                  "recommendationPayload": {"riskState": "CRITICAL"}
                }
                """)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("executable");
    }

    private CopilotContextIntelligenceEngine engine(OntologyClient ontologyClient, RulClient rulClient, AgentClient agentClient) {
        return new CopilotContextIntelligenceEngine(ontologyClient, rulClient, agentClient, classifier, mapper);
    }

    private JsonNode json(String json) throws Exception {
        return mapper.readTree(json);
    }

    private JsonNode fixture(String id) {
        var root = mapper.createObjectNode();
        root.putObject("metadata")
                .put("fixtureBacked", true)
                .put("productionData", false)
                .put("source", "docs/fixtures/v3")
                .put("warning", "fixture-backed reference data only");
        root.putObject("data").put("id", id);
        return root;
    }

    private class FakeOntologyClient implements OntologyClient {
        @Override
        public JsonNode graph(String containerId) {
            return fixture(containerId);
        }

        @Override
        public JsonNode v3ShipmentContext(String shipmentId) {
            return fixture(shipmentId);
        }

        @Override
        public JsonNode v3CustomerImpact(String customerId) {
            return fixture(customerId);
        }

        @Override
        public JsonNode v3IncidentTimeline(String incidentId) {
            return fixture(incidentId);
        }

        @Override
        public JsonNode v3ReplayLinkedIncidentContext(String replayRunId) {
            return fixture(replayRunId);
        }

        @Override
        public JsonNode v3DigitalTwinShipment(String shipmentId) {
            return fixture("twin-" + shipmentId);
        }

        @Override
        public JsonNode v3DigitalTwinShipmentTimeline(String shipmentId) {
            return fixture("timeline-" + shipmentId);
        }

        @Override
        public JsonNode v3DigitalTwinLane(String laneId) {
            return fixture(laneId);
        }

        @Override
        public JsonNode v3DigitalTwinReplaySnapshot(String replaySnapshotId) {
            return fixture(replaySnapshotId);
        }
    }

    private static class ThrowingOntologyClient implements OntologyClient {
        @Override
        public JsonNode graph(String containerId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode v3ShipmentContext(String shipmentId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode v3DigitalTwinShipment(String shipmentId) {
            throw new IllegalStateException("ontology unavailable");
        }

        @Override
        public JsonNode v3DigitalTwinShipmentTimeline(String shipmentId) {
            throw new IllegalStateException("ontology unavailable");
        }
    }

    private class FakeRulClient implements RulClient {
        @Override
        public JsonNode modelHealth() {
            return mapper.createObjectNode();
        }

        @Override
        public JsonNode v3PredictionInfer(JsonNode request) {
            return fixture("prediction");
        }
    }

    private static class ThrowingRulClient implements RulClient {
        @Override
        public JsonNode modelHealth() {
            throw new IllegalStateException("rul unavailable");
        }

        @Override
        public JsonNode v3PredictionInfer(JsonNode request) {
            throw new IllegalStateException("rul unavailable");
        }
    }

    private class FakeAgentClient implements AgentClient {
        @Override
        public AgentStatusView status() {
            return null;
        }

        @Override
        public JsonNode decisions(MultiValueMap<String, String> queryParams) {
            return mapper.createObjectNode();
        }

        @Override
        public JsonNode v3Recommendations(JsonNode request) {
            return fixture("recommendation").deepCopy();
        }

        @Override
        public Object setKillSwitch(KillSwitchRequest request) {
            return null;
        }

        @Override
        public Object approve(String decisionId) {
            return null;
        }

        @Override
        public Object reject(String decisionId) {
            return null;
        }
    }

    private static class ThrowingAgentClient implements AgentClient {
        @Override
        public AgentStatusView status() {
            throw new IllegalStateException("agent unavailable");
        }

        @Override
        public JsonNode decisions(MultiValueMap<String, String> queryParams) {
            throw new IllegalStateException("agent unavailable");
        }

        @Override
        public JsonNode v3Recommendations(JsonNode request) {
            throw new IllegalStateException("agent unavailable");
        }

        @Override
        public Object setKillSwitch(KillSwitchRequest request) {
            throw new IllegalStateException("agent unavailable");
        }

        @Override
        public Object approve(String decisionId) {
            throw new IllegalStateException("agent unavailable");
        }

        @Override
        public Object reject(String decisionId) {
            throw new IllegalStateException("agent unavailable");
        }
    }

    private class ExecutableAgentClient extends FakeAgentClient {
        @Override
        public JsonNode v3Recommendations(JsonNode request) {
            return mapper.createObjectNode()
                    .put("executable", true);
        }
    }
}
