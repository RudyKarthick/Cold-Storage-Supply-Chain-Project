package com.cco.agent.domain.service.guardrails;

import com.cco.agent.config.AgentProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ToolAllowListTest {

    @Test
    void onlyAllowsExpediteAndRollbackExpedite() {
        ToolAllowList allowList = new ToolAllowList(new AgentProperties());

        assertThat(allowList.evaluate("EXPEDITE").allowed()).isTrue();
        assertThat(allowList.evaluate("ROLLBACK_EXPEDITE").allowed()).isTrue();

        var blocked = allowList.evaluate("CHANGE_DESTINATION");
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.reason()).isEqualTo("ACTION_NOT_ALLOWLISTED");
    }
}
