package com.cco.agent.api;

import com.cco.agent.domain.port.KillSwitchPort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/agent/kill-switch")
public class KillSwitchController {

    private final KillSwitchPort killSwitchPort;

    public KillSwitchController(KillSwitchPort killSwitchPort) {
        this.killSwitchPort = killSwitchPort;
    }

    @GetMapping
    public KillSwitchState get() {
        return new KillSwitchState(killSwitchPort.enabled());
    }

    @PostMapping
    public KillSwitchState set(@RequestBody KillSwitchState state) {
        killSwitchPort.setEnabled(state.enabled());
        return new KillSwitchState(killSwitchPort.enabled());
    }

    public record KillSwitchState(boolean enabled) {
    }
}
