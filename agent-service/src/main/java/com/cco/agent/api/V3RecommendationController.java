package com.cco.agent.api;

import com.cco.agent.domain.decisionintelligence.BusinessPolicyEvaluation;
import com.cco.agent.domain.decisionintelligence.BusinessPolicyEvaluator;
import com.cco.agent.domain.decisionintelligence.CommoditySensitivityLevel;
import com.cco.agent.domain.decisionintelligence.CustomerPriority;
import com.cco.agent.domain.decisionintelligence.DecisionContext;
import com.cco.agent.domain.decisionintelligence.DeterministicRecommendationScorer;
import com.cco.agent.domain.decisionintelligence.DomainContextSummary;
import com.cco.agent.domain.decisionintelligence.FeasibilityStatus;
import com.cco.agent.domain.decisionintelligence.GuardrailStatus;
import com.cco.agent.domain.decisionintelligence.OperationalConstraints;
import com.cco.agent.domain.decisionintelligence.OperationalCostCategory;
import com.cco.agent.domain.decisionintelligence.PredictionSummary;
import com.cco.agent.domain.decisionintelligence.RankedRecommendation;
import com.cco.agent.domain.decisionintelligence.RecommendationOption;
import com.cco.agent.domain.decisionintelligence.RiskSeverity;
import com.cco.agent.domain.decisionintelligence.RiskStateSummary;
import com.cco.agent.domain.decisionintelligence.ShipmentContextSummary;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/v3/decision-intelligence")
public class V3RecommendationController {

    private static final String WARNING = "V3 recommendations are advisory only and do not trigger live actions.";

    private final DeterministicRecommendationScorer scorer;
    private final BusinessPolicyEvaluator policyEvaluator;
    private final ObjectMapper objectMapper;

    public V3RecommendationController(ObjectMapper objectMapper) {
        this(new DeterministicRecommendationScorer(), new BusinessPolicyEvaluator(), objectMapper);
    }

    V3RecommendationController(
            DeterministicRecommendationScorer scorer,
            BusinessPolicyEvaluator policyEvaluator,
            ObjectMapper objectMapper
    ) {
        this.scorer = scorer;
        this.policyEvaluator = policyEvaluator;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/recommendations")
    public ResponseEntity<JsonNode> recommendations(@RequestBody JsonNode request) {
        try {
            DecisionContext context = parseContext(request);
            List<RecommendationOption> options = parseOptions(request);
            List<RankedRecommendation> ranked = scorer.rank(context, options);
            return ResponseEntity.ok(response(context, ranked));
        } catch (IllegalArgumentException ex) {
            ObjectNode body = objectMapper.createObjectNode()
                    .put("error", "invalid_recommendation_request")
                    .put("message", ex.getMessage())
                    .put("advisoryOnly", true)
                    .put("executable", false)
                    .put("warning", WARNING);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
        }
    }

    private DecisionContext parseContext(JsonNode request) {
        if (request == null || request.isNull() || !request.isObject()) {
            throw new IllegalArgumentException("request body must be a JSON object");
        }
        JsonNode prediction = request.path("predictionSummary");
        JsonNode domain = request.path("domainContextSummary");
        JsonNode risk = request.path("riskStateSummary");
        JsonNode shipment = request.path("shipmentContextSummary");
        JsonNode constraints = request.path("operationalConstraints");

        return new DecisionContext(
                text(request, "contextId", "v3-advisory-context"),
                text(request, "containerId", "container-v3-demo"),
                new PredictionSummary(
                        bool(prediction, "evidenceAvailable", false),
                        number(prediction, "maxPredictionScore", 0.0),
                        number(prediction, "confidence", 0.0),
                        text(prediction, "summary", "Prediction evidence not provided.")
                ),
                new DomainContextSummary(
                        bool(domain, "contextAvailable", false),
                        enumValue(domain, "customerPriority", CustomerPriority.class, CustomerPriority.UNKNOWN),
                        bool(domain, "slaAtRisk", false),
                        bool(domain, "highValueShipment", false),
                        text(domain, "summary", "Domain context not provided.")
                ),
                new RiskStateSummary(
                        enumValue(risk, "severity", RiskSeverity.class, RiskSeverity.UNKNOWN),
                        text(risk, "summary", "Risk summary not provided.")
                ),
                new ShipmentContextSummary(
                        nullableText(shipment, "shipmentId"),
                        nullableText(shipment, "customerId"),
                        nullableText(shipment, "slaPolicyId")
                ),
                enumValue(request, "commoditySensitivity", CommoditySensitivityLevel.class, CommoditySensitivityLevel.UNKNOWN),
                new OperationalConstraints(
                        bool(constraints, "refrigerationCapacityAvailable", false),
                        bool(constraints, "operatorCapacityAvailable", false),
                        bool(constraints, "laneDisruption", false),
                        integer(constraints, "missingEvidenceCount", 0)
                ),
                enumValue(request, "guardrailStatus", GuardrailStatus.class, GuardrailStatus.UNKNOWN),
                bool(request, "hitlRequired", false)
        );
    }

    private List<RecommendationOption> parseOptions(JsonNode request) {
        JsonNode supplied = request.path("recommendationOptions");
        if (!supplied.isArray() || supplied.isEmpty()) {
            return defaultOptions();
        }
        return supplied.findValuesAsText("optionId").isEmpty()
                ? defaultOptions()
                : streamOptions(supplied);
    }

    private List<RecommendationOption> streamOptions(JsonNode supplied) {
        return java.util.stream.StreamSupport.stream(supplied.spliterator(), false)
                .map(this::parseOption)
                .toList();
    }

    private RecommendationOption parseOption(JsonNode node) {
        return new RecommendationOption(
                text(node, "optionId", "option-" + Math.abs(node.hashCode())),
                text(node, "actionType", "ADVISORY_REVIEW"),
                text(node, "actionLabel", "Operator review"),
                text(node, "expectedBenefit", "Expected benefit is qualitative only."),
                text(node, "riskReductionRationale", "Advisory review may reduce unresolved operational risk."),
                enumValue(node, "operationalCostCategory", OperationalCostCategory.class, OperationalCostCategory.UNKNOWN),
                enumValue(node, "feasibilityStatus", FeasibilityStatus.class, FeasibilityStatus.UNKNOWN),
                enumValue(node, "guardrailStatus", GuardrailStatus.class, GuardrailStatus.UNKNOWN),
                bool(node, "requiresHumanApproval", true),
                text(node, "explanationSummary", "Advisory option for operator review."),
                bool(node, "advisoryOnly", true)
        );
    }

    private List<RecommendationOption> defaultOptions() {
        return List.of(
                new RecommendationOption(
                        "notify-operator",
                        "NOTIFY_OPERATOR",
                        "Notify operator",
                        "Improve operator visibility.",
                        "Operator review can reduce unresolved risk.",
                        OperationalCostCategory.LOW,
                        FeasibilityStatus.FEASIBLE,
                        GuardrailStatus.ALLOWED,
                        true,
                        "Advisory notification for operator review.",
                        true
                ),
                new RecommendationOption(
                        "continue-monitoring",
                        "MONITOR_ONLY",
                        "Continue monitoring",
                        "Avoid unnecessary operational disruption.",
                        "Monitoring keeps risk visible without action.",
                        OperationalCostCategory.LOW,
                        FeasibilityStatus.FEASIBLE,
                        GuardrailStatus.ALLOWED,
                        false,
                        "Advisory monitoring only.",
                        true
                )
        );
    }

    private JsonNode response(DecisionContext context, List<RankedRecommendation> ranked) {
        ObjectNode root = objectMapper.createObjectNode()
                .put("advisoryOnly", true)
                .put("executable", false)
                .put("warning", WARNING)
                .put("contextId", context.contextId())
                .put("containerId", context.containerId())
                .put("hitlRequired", context.hitlRequired())
                .put("guardrailStatus", context.guardrailStatus().name());
        ObjectNode metadata = objectMapper.createObjectNode()
                .put("runtimeDecisionBehaviorChanged", false)
                .put("actionsExecuted", false)
                .put("decisionMutation", false)
                .put("llmUsed", false)
                .put("auditSeparationPreserved", true)
                .put("auditRecordType", "ADVISORY_RECOMMENDATION_METADATA_ONLY");
        root.set("metadata", metadata);
        ArrayNode recommendations = objectMapper.createArrayNode();
        for (RankedRecommendation recommendation : ranked) {
            BusinessPolicyEvaluation policyEvaluation = policyEvaluator.evaluate(context, recommendation.option());
            recommendations.add(recommendationNode(recommendation, policyEvaluation));
        }
        root.set("recommendations", recommendations);
        return root;
    }

    private ObjectNode recommendationNode(RankedRecommendation recommendation, BusinessPolicyEvaluation policyEvaluation) {
        RecommendationOption option = recommendation.option();
        ObjectNode node = objectMapper.createObjectNode()
                .put("optionId", option.optionId())
                .put("actionType", option.actionType())
                .put("actionLabel", option.actionLabel())
                .put("expectedBenefit", option.expectedBenefit())
                .put("riskReductionRationale", option.riskReductionRationale())
                .put("operationalCostCategory", option.operationalCostCategory().name())
                .put("feasibilityStatus", option.feasibilityStatus().name())
                .put("guardrailStatus", option.guardrailStatus().name())
                .put("requiresHumanApproval", option.requiresHumanApproval() || policyEvaluation.hitlRequired())
                .put("advisoryOnly", true)
                .put("executable", false)
                .put("explanation", recommendation.explanation());
        node.set("ranking", objectMapper.valueToTree(recommendation.ranking()));
        node.set("policyFactors", objectMapper.valueToTree(policyEvaluation.factors()));
        node.set("policies", objectMapper.valueToTree(policyEvaluation.policies()));
        node.set("limitations", objectMapper.valueToTree(recommendation.ranking().limitations()));
        node.set("costImpactEstimate", objectMapper.valueToTree(policyEvaluation.costImpactEstimate()));
        return node;
    }

    private String text(JsonNode node, String field, String defaultValue) {
        String value = nullableText(node, field);
        return value == null ? defaultValue : value;
    }

    private String nullableText(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || node.path(field).isMissingNode() || node.path(field).isNull()) {
            return null;
        }
        String value = node.path(field).asText();
        return value == null || value.isBlank() ? null : value;
    }

    private boolean bool(JsonNode node, String field, boolean defaultValue) {
        return node == null || node.isMissingNode() || node.path(field).isMissingNode()
                ? defaultValue
                : node.path(field).asBoolean(defaultValue);
    }

    private double number(JsonNode node, String field, double defaultValue) {
        return node == null || node.isMissingNode() || node.path(field).isMissingNode()
                ? defaultValue
                : node.path(field).asDouble(defaultValue);
    }

    private int integer(JsonNode node, String field, int defaultValue) {
        return node == null || node.isMissingNode() || node.path(field).isMissingNode()
                ? defaultValue
                : node.path(field).asInt(defaultValue);
    }

    private <T extends Enum<T>> T enumValue(JsonNode node, String field, Class<T> enumType, T defaultValue) {
        String value = nullableText(node, field);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Enum.valueOf(enumType, value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(field + " must be one of " + List.of(enumType.getEnumConstants()));
        }
    }
}
