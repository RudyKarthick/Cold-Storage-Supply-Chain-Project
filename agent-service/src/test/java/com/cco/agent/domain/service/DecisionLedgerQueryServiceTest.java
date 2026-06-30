package com.cco.agent.domain.service;

import com.cco.agent.persistence.postgres.DecisionLedgerEntity;
import com.cco.agent.persistence.postgres.DecisionLedgerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DecisionLedgerQueryServiceTest {

    private final DecisionLedgerRepository repository = mock(DecisionLedgerRepository.class);
    private final DecisionLedgerQueryService service = new DecisionLedgerQueryService(repository);

    @Test
    void returnsPaginatedDecisionViewsWithExistingLedgerFields() {
        var entity = new DecisionLedgerEntity(
                "decision-1",
                "container-1",
                "PROPOSE",
                "RUL_BREACH",
                "RULES",
                0.82,
                "{\"actionType\":\"EXPEDITE\",\"reason\":\"protect cargo\"}",
                "[{\"guardrail\":\"KILL_SWITCH\",\"allowed\":true,\"reason\":\"enabled\"}]",
                Instant.parse("2026-06-30T08:00:00Z")
        );
        when(repository.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(invocation -> new PageImpl<>(List.of(entity), invocation.getArgument(1), 1));

        var page = service.find("container-1", "propose", null, "rules",
                Instant.parse("2026-06-30T00:00:00Z"),
                Instant.parse("2026-06-30T12:00:00Z"),
                0,
                10);

        assertThat(page.items()).hasSize(1);
        var decision = page.items().getFirst();
        assertThat(decision.decisionId()).isEqualTo("decision-1");
        assertThat(decision.containerId()).isEqualTo("container-1");
        assertThat(decision.outcome()).isEqualTo("PROPOSE");
        assertThat(decision.source()).isEqualTo("RULES");
        assertThat(decision.confidence()).isEqualTo(0.82);
        assertThat(decision.reason()).isEqualTo("RUL_BREACH");
        assertThat(decision.actionType()).isEqualTo("EXPEDITE");
        assertThat(decision.humanApprovalRequired()).isFalse();
        assertThat(decision.guardrails()).hasSize(1);
        assertThat(page.totalItems()).isEqualTo(1);

        verify(repository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void statusAliasFiltersHumanApprovalOutcomeAndClampsPageSize() {
        var entity = new DecisionLedgerEntity(
                "decision-2",
                "container-2",
                "DEFER_TO_HUMAN",
                "HUMAN_APPROVAL_REQUIRED_PHARMA",
                "LLM",
                0.61,
                null,
                "[]",
                Instant.parse("2026-06-30T09:00:00Z")
        );
        when(repository.findAll(any(Specification.class), any(Pageable.class)))
                .thenAnswer(invocation -> {
                    Pageable pageable = invocation.getArgument(1);
                    assertThat(pageable.getPageNumber()).isZero();
                    assertThat(pageable.getPageSize()).isEqualTo(100);
                    assertThat(pageable.getSort().getOrderFor("createdAt")).isNotNull();
                    return new PageImpl<>(List.of(entity), pageable, 1);
                });

        var page = service.find(null, null, "defer_to_human", "llm", null, null, -3, 500);

        assertThat(page.items()).hasSize(1);
        assertThat(page.items().getFirst().humanApprovalRequired()).isTrue();
        assertThat(page.items().getFirst().actionType()).isNull();
    }
}
