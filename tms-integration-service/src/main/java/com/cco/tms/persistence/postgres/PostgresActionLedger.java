package com.cco.tms.persistence.postgres;

import com.cco.tms.domain.model.ActionOutcome;
import com.cco.tms.domain.port.ActionLedgerPort;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
public class PostgresActionLedger implements ActionLedgerPort {

    private final ActionLedgerRepository repository;

    public PostgresActionLedger(ActionLedgerRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<ActionOutcome> findByIdempotencyKey(String idempotencyKey) {
        return repository.findById(idempotencyKey).map(this::toDomain);
    }

    @Override
    public ActionOutcome save(ActionOutcome outcome) {
        return toDomain(repository.save(toEntity(outcome)));
    }

    private ActionLedgerEntity toEntity(ActionOutcome outcome) {
        return new ActionLedgerEntity(
                outcome.idempotencyKey(),
                outcome.actionId(),
                outcome.containerId(),
                outcome.carrierId(),
                outcome.actionType(),
                outcome.status().name(),
                outcome.reason(),
                outcome.tmsReference(),
                outcome.occurredAt()
        );
    }

    private ActionOutcome toDomain(ActionLedgerEntity entity) {
        return new ActionOutcome(
                entity.getIdempotencyKey(),
                entity.getActionId(),
                entity.getContainerId(),
                entity.getCarrierId(),
                entity.getActionType(),
                ActionOutcome.Status.valueOf(entity.getStatus()),
                entity.getReason(),
                entity.getTmsReference(),
                entity.getOccurredAt(),
                Map.of()
        );
    }
}
