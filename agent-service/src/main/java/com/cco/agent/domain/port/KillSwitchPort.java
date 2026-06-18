package com.cco.agent.domain.port;

public interface KillSwitchPort {
    boolean enabled();

    void setEnabled(boolean enabled);
}
