package com.cco.agent.support;

import com.cco.agent.domain.model.GroundingContext;
import com.cco.agent.domain.model.RiskSignal;
import com.cco.agent.domain.port.GroundingPort;

import java.util.List;

public class FakeGrounding implements GroundingPort {

    @Override
    public GroundingContext retrieve(RiskSignal riskSignal) {
        String text = riskSignal.containerId().contains("pharma")
                ? "insulin vaccine pharma cargo requires human approval"
                : "salmon perishable cargo can be expedited when risk is critical";
        return new GroundingContext(List.of(new GroundingContext.GroundingChunk(text, "fixture", 1.0)));
    }
}
