package com.cco.agent.domain.port;

import com.cco.agent.domain.model.GroundingContext;
import com.cco.agent.domain.model.RiskSignal;

public interface GroundingPort {
    GroundingContext retrieve(RiskSignal riskSignal);
}
