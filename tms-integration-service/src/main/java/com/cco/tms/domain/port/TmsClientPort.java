package com.cco.tms.domain.port;

import com.cco.tms.domain.model.ProposedAction;
import com.cco.tms.domain.model.TmsExecutionResult;

public interface TmsClientPort {
    TmsExecutionResult expedite(ProposedAction action);

    TmsExecutionResult rollbackExpedite(ProposedAction action);
}
