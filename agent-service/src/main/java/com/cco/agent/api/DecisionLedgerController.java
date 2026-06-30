package com.cco.agent.api;

import com.cco.agent.api.dto.AgentDecisionPageView;
import com.cco.agent.domain.service.DecisionLedgerQueryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/agent/decisions")
public class DecisionLedgerController {

    private final DecisionLedgerQueryService queryService;

    public DecisionLedgerController(DecisionLedgerQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping
    public AgentDecisionPageView decisions(@RequestParam(required = false) String containerId,
                                           @RequestParam(required = false) String outcome,
                                           @RequestParam(required = false) String status,
                                           @RequestParam(required = false) String source,
                                           @RequestParam(required = false)
                                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                           @RequestParam(required = false)
                                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "25") int size) {
        return queryService.find(containerId, outcome, status, source, from, to, page, size);
    }
}
