package com.cco.tms.domain.service;

import com.cco.events.tms.AgentActionProposed;
import com.cco.tms.domain.model.ActionOutcome;
import com.cco.tms.domain.model.ProposedAction;
import com.cco.tms.domain.model.TmsExecutionResult;
import com.cco.tms.domain.model.ValidationResult;
import com.cco.tms.domain.port.ActionExecutedPublisher;
import com.cco.tms.domain.port.ActionLedgerPort;
import com.cco.tms.domain.port.TmsClientPort;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

@Service
public class ActionExecutionService {

    private final ActionValidator validator;
    private final ActionLedgerPort actionLedger;
    private final TmsClientPort tmsClient;
    private final ActionExecutedPublisher publisher;
    private final Counter duplicateCounter;

    public ActionExecutionService(ActionValidator validator,
                                  ActionLedgerPort actionLedger,
                                  TmsClientPort tmsClient,
                                  ActionExecutedPublisher publisher,
                                  MeterRegistry meterRegistry) {
        this.validator = validator;
        this.actionLedger = actionLedger;
        this.tmsClient = tmsClient;
        this.publisher = publisher;
        this.duplicateCounter = meterRegistry.counter("tms.actions.duplicate");
    }

    public ActionOutcome process(AgentActionProposed event) {
        ProposedAction action = ProposedAction.from(event);
        Optional<ActionOutcome> existing = actionLedger.findByIdempotencyKey(action.idempotencyKey());
        if (existing.isPresent()) {
            duplicateCounter.increment();
            return existing.get();
        }

        ValidationResult validation = validator.validate(action);
        if (!validation.allowed()) {
            return saveAndPublish(outcome(action, ActionOutcome.Status.REJECTED, validation.reason(), null, Map.of()));
        }

        try {
            TmsExecutionResult result = switch (validation.actionType()) {
                case EXPEDITE -> tmsClient.expedite(action);
                case ROLLBACK_EXPEDITE -> tmsClient.rollbackExpedite(action);
            };
            if (result.accepted()) {
                return saveAndPublish(outcome(action, ActionOutcome.Status.EXECUTED, result.reason(),
                        result.tmsReference(), result.details()));
            }
            return saveAndPublish(outcome(action, ActionOutcome.Status.FAILED, result.reason(),
                    result.tmsReference(), result.details()));
        } catch (RuntimeException ex) {
            return saveAndPublish(outcome(action, ActionOutcome.Status.FAILED, ex.getMessage(), null, Map.of()));
        }
    }

    private ActionOutcome saveAndPublish(ActionOutcome outcome) {
        ActionOutcome saved = actionLedger.save(outcome);
        publisher.publish(saved);
        return saved;
    }

    private ActionOutcome outcome(ProposedAction action,
                                  ActionOutcome.Status status,
                                  String reason,
                                  String tmsReference,
                                  Map<String, Object> details) {
        return new ActionOutcome(
                action.idempotencyKey(),
                action.actionId(),
                action.containerId(),
                action.carrierId(),
                action.rawActionType(),
                status,
                reason,
                tmsReference,
                Instant.now(),
                details == null ? Map.of() : Map.copyOf(details)
        );
    }
}
