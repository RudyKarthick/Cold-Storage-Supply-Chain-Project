package com.cco.agent.domain.port;

import com.cco.agent.domain.model.GroundingContext;
import com.cco.agent.domain.model.RiskSignal;

public interface ReasoningPort {
    ReasoningResult reason(RiskSignal riskSignal, GroundingContext groundingContext);

    record ReasoningResult(boolean usable, double confidence, String explanation, String proposedActionType) {
    }
}
