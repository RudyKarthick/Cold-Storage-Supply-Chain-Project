package com.cco.agent.support;

import com.cco.agent.domain.model.GroundingContext;
import com.cco.agent.domain.model.RiskSignal;
import com.cco.agent.domain.port.ReasoningPort;

public class FakeReasoningModel implements ReasoningPort {

    private ReasoningResult result = new ReasoningResult(true, 0.95, "expedite critical risk", "EXPEDITE");
    private RuntimeException failure;

    @Override
    public ReasoningResult reason(RiskSignal riskSignal, GroundingContext groundingContext) {
        if (failure != null) {
            throw failure;
        }
        return result;
    }

    public void returns(ReasoningResult result) {
        this.result = result;
        this.failure = null;
    }

    public void throwsFailure(RuntimeException failure) {
        this.failure = failure;
    }
}
