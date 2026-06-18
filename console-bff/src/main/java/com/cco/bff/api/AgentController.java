package com.cco.bff.api;

import com.cco.bff.api.dto.AgentStatusView;
import com.cco.bff.api.dto.KillSwitchRequest;
import com.cco.bff.clients.AgentClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bff/agent")
public class AgentController {

    private final AgentClient agentClient;

    public AgentController(AgentClient agentClient) {
        this.agentClient = agentClient;
    }

    @GetMapping("/status")
    public AgentStatusView status() {
        return agentClient.status();
    }

    @PostMapping("/kill-switch")
    public Object setKillSwitch(@RequestBody KillSwitchRequest request) {
        return agentClient.setKillSwitch(request);
    }

    @PostMapping("/approvals/{decisionId}/approve")
    public Object approve(@PathVariable String decisionId) {
        return agentClient.approve(decisionId);
    }

    @PostMapping("/approvals/{decisionId}/reject")
    public Object reject(@PathVariable String decisionId) {
        return agentClient.reject(decisionId);
    }
}
