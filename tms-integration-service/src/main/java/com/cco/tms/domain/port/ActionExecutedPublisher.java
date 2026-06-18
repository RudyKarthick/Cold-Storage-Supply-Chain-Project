package com.cco.tms.domain.port;

import com.cco.tms.domain.model.ActionOutcome;

public interface ActionExecutedPublisher {
    void publish(ActionOutcome outcome);
}
