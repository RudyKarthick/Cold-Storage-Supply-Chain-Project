package com.cco.agent.domain.service;

import com.cco.agent.api.dto.AgentDecisionPageView;
import com.cco.agent.api.dto.AgentDecisionView;
import com.cco.agent.domain.model.AgentDecision;
import com.cco.agent.domain.model.DecisionSource;
import com.cco.agent.persistence.postgres.DecisionLedgerEntity;
import com.cco.agent.persistence.postgres.DecisionLedgerRepository;
import com.cco.events.serde.CcoObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Locale;

@Service
public class DecisionLedgerQueryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final DecisionLedgerRepository repository;
    private final ObjectMapper objectMapper = CcoObjectMapper.create();

    public DecisionLedgerQueryService(DecisionLedgerRepository repository) {
        this.repository = repository;
    }

    public AgentDecisionPageView find(String containerId,
                                      String outcome,
                                      String status,
                                      String source,
                                      Instant from,
                                      Instant to,
                                      int page,
                                      int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
        var pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = repository.findAll(specification(
                blankToNull(containerId),
                normalizeOutcome(firstPresent(outcome, status)),
                normalizeSource(source),
                from,
                to
        ), pageable);

        return new AgentDecisionPageView(
                result.getContent().stream().map(this::toView).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    private Specification<DecisionLedgerEntity> specification(String containerId,
                                                              String outcome,
                                                              String source,
                                                              Instant from,
                                                              Instant to) {
        return (root, query, cb) -> {
            var predicates = new ArrayList<Predicate>();
            if (containerId != null) {
                predicates.add(cb.equal(root.get("containerId"), containerId));
            }
            if (outcome != null) {
                predicates.add(cb.equal(root.get("outcome"), outcome));
            }
            if (source != null) {
                predicates.add(cb.equal(root.get("source"), source));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private AgentDecisionView toView(DecisionLedgerEntity entity) {
        JsonNode proposedAction = readNullable(entity.getProposedActionJson());
        JsonNode guardrails = readNullable(entity.getGuardrailsJson());
        return new AgentDecisionView(
                entity.getDecisionId(),
                entity.getContainerId(),
                entity.getOutcome(),
                entity.getSource(),
                entity.getConfidence(),
                entity.getReason(),
                actionType(proposedAction),
                AgentDecision.DecisionOutcome.DEFER_TO_HUMAN.name().equals(entity.getOutcome()),
                proposedAction,
                guardrails,
                entity.getCreatedAt()
        );
    }

    private JsonNode readNullable(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (Exception ex) {
            return null;
        }
    }

    private String actionType(JsonNode proposedAction) {
        if (proposedAction == null || !proposedAction.hasNonNull("actionType")) {
            return null;
        }
        return proposedAction.path("actionType").asText();
    }

    private String normalizeOutcome(String value) {
        String normalized = blankToNull(value);
        if (normalized == null) {
            return null;
        }
        return AgentDecision.DecisionOutcome.valueOf(normalized.toUpperCase(Locale.ROOT)).name();
    }

    private String normalizeSource(String value) {
        String normalized = blankToNull(value);
        if (normalized == null) {
            return null;
        }
        return DecisionSource.valueOf(normalized.toUpperCase(Locale.ROOT)).name();
    }

    private String firstPresent(String first, String second) {
        String normalized = blankToNull(first);
        return normalized == null ? blankToNull(second) : normalized;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
