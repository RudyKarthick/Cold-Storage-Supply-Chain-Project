package com.cco.agent.api;

import com.cco.agent.domain.model.AgentDecision;
import com.cco.agent.domain.port.HumanApprovalPort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/agent/approvals")
public class ApprovalController {

    private final HumanApprovalPort humanApprovalPort;

    public ApprovalController(HumanApprovalPort humanApprovalPort) {
        this.humanApprovalPort = humanApprovalPort;
    }

    @GetMapping
    public List<AgentDecision> pending() {
        return humanApprovalPort.pendingApprovals();
    }

    @PostMapping("/{decisionId}/approve")
    public ApprovalResult approve(@PathVariable String decisionId) {
        return new ApprovalResult(decisionId, humanApprovalPort.approve(decisionId));
    }

    @PostMapping("/{decisionId}/reject")
    public ApprovalResult reject(@PathVariable String decisionId) {
        return new ApprovalResult(decisionId, humanApprovalPort.reject(decisionId));
    }

    public record ApprovalResult(String decisionId, boolean updated) {
    }
}
