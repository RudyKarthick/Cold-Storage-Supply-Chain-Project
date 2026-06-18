package com.cco.tms.domain.port;

import com.cco.tms.domain.model.ActionOutcome;

import java.util.Optional;

public interface ActionLedgerPort {
    Optional<ActionOutcome> findByIdempotencyKey(String idempotencyKey);

    ActionOutcome save(ActionOutcome outcome);
}
