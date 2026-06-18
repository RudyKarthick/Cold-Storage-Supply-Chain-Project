package com.cco.tms.domain.service;

import com.cco.events.tms.AgentActionProposed;
import com.cco.tms.domain.model.ActionOutcome;
import com.cco.tms.domain.model.TmsExecutionResult;
import com.cco.tms.domain.port.ActionExecutedPublisher;
import com.cco.tms.domain.port.ActionLedgerPort;
import com.cco.tms.domain.port.TmsClientPort;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ActionExecutionServiceTest {

    @Test
    void duplicateIdempotencyKeyReturnsExistingOutcomeWithoutCallingTmsAgain() {
        InMemoryLedger ledger = new InMemoryLedger();
        RecordingTmsClient tmsClient = new RecordingTmsClient();
        RecordingPublisher publisher = new RecordingPublisher();
        ActionExecutionService service = service(ledger, tmsClient, publisher);

        AgentActionProposed event = event("idem-1", "EXPEDITE");
        ActionOutcome first = service.process(event);
        ActionOutcome duplicate = service.process(event);

        assertThat(first.status()).isEqualTo(ActionOutcome.Status.EXECUTED);
        assertThat(duplicate).isEqualTo(first);
        assertThat(tmsClient.calls).isEqualTo(1);
        assertThat(publisher.published).hasSize(1);
    }

    @Test
    void rejectedActionIsSavedAndPublishedWithoutCallingTms() {
        InMemoryLedger ledger = new InMemoryLedger();
        RecordingTmsClient tmsClient = new RecordingTmsClient();
        RecordingPublisher publisher = new RecordingPublisher();
        ActionExecutionService service = service(ledger, tmsClient, publisher);

        ActionOutcome outcome = service.process(event("idem-2", "CANCEL"));

        assertThat(outcome.status()).isEqualTo(ActionOutcome.Status.REJECTED);
        assertThat(outcome.reason()).contains("not allowlisted");
        assertThat(tmsClient.calls).isZero();
        assertThat(publisher.published).singleElement().satisfies(published ->
                assertThat(published.status()).isEqualTo(ActionOutcome.Status.REJECTED));
    }

    private ActionExecutionService service(InMemoryLedger ledger,
                                           RecordingTmsClient tmsClient,
                                           RecordingPublisher publisher) {
        return new ActionExecutionService(
                new ActionValidator(),
                ledger,
                tmsClient,
                publisher,
                new SimpleMeterRegistry()
        );
    }

    private AgentActionProposed event(String idempotencyKey, String actionType) {
        return new AgentActionProposed(
                "act-" + idempotencyKey,
                idempotencyKey,
                "container-1",
                "carrier-1",
                actionType,
                5,
                2,
                null,
                "test",
                Instant.parse("2026-06-13T00:00:00Z"),
                Map.of()
        );
    }

    private static class InMemoryLedger implements ActionLedgerPort {
        private final Map<String, ActionOutcome> outcomes = new LinkedHashMap<>();

        @Override
        public Optional<ActionOutcome> findByIdempotencyKey(String idempotencyKey) {
            return Optional.ofNullable(outcomes.get(idempotencyKey));
        }

        @Override
        public ActionOutcome save(ActionOutcome outcome) {
            outcomes.put(outcome.idempotencyKey(), outcome);
            return outcome;
        }
    }

    private static class RecordingTmsClient implements TmsClientPort {
        private int calls;

        @Override
        public TmsExecutionResult expedite(com.cco.tms.domain.model.ProposedAction action) {
            calls++;
            return TmsExecutionResult.accepted("tms-ref-1", Map.of("accepted", true));
        }

        @Override
        public TmsExecutionResult rollbackExpedite(com.cco.tms.domain.model.ProposedAction action) {
            calls++;
            return TmsExecutionResult.accepted("tms-ref-rollback", Map.of("accepted", true));
        }
    }

    private static class RecordingPublisher implements ActionExecutedPublisher {
        private final List<ActionOutcome> published = new ArrayList<>();

        @Override
        public void publish(ActionOutcome outcome) {
            published.add(outcome);
        }
    }
}
