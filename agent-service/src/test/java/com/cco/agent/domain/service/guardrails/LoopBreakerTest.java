package com.cco.agent.domain.service.guardrails;

import com.cco.agent.config.AgentProperties;
import com.cco.agent.support.InMemoryPorts;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoopBreakerTest {

    @Test
    void nthProposalInWindowIsBlocked() {
        AgentProperties properties = new AgentProperties();
        properties.setProposalsPerContainerWindow(1);
        LoopBreaker breaker = new LoopBreaker(new InMemoryPorts.RateLimiter(), new InMemoryPorts.LoopStore(), properties);

        assertThat(breaker.evaluate("container-1", "EXPEDITE").allowed()).isTrue();

        var blocked = breaker.evaluate("container-1", "EXPEDITE");
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.reason()).isEqualTo("RATE_LIMIT_EXCEEDED");
    }

    @Test
    void blocksOscillatingActionLoop() {
        AgentProperties properties = new AgentProperties();
        properties.setProposalsPerContainerWindow(10);
        InMemoryPorts.LoopStore store = new InMemoryPorts.LoopStore();
        store.recordAction("container-1", "EXPEDITE", 3);
        store.recordAction("container-1", "ROLLBACK_EXPEDITE", 3);
        LoopBreaker breaker = new LoopBreaker(new InMemoryPorts.RateLimiter(), store, properties);

        var blocked = breaker.evaluate("container-1", "EXPEDITE");

        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.reason()).isEqualTo("LOOP_DETECTED");
    }
}
