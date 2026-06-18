package com.cco.risk.api;

import com.cco.risk.api.dto.RiskStateView;
import com.cco.risk.domain.service.RiskService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/risk")
public class RiskController {

    private final RiskService riskService;

    public RiskController(RiskService riskService) {
        this.riskService = riskService;
    }

    @GetMapping("/{containerId}")
    public ResponseEntity<RiskStateView> getRisk(@PathVariable String containerId) {
        return riskService.findState(containerId)
                .map(RiskStateView::from)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
