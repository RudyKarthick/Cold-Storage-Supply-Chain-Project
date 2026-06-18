package com.cco.audit.api;

import com.cco.audit.api.dto.LineageView;
import com.cco.audit.domain.port.AuditStorePort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
public class AuditQueryController {

    private final AuditStorePort store;

    public AuditQueryController(AuditStorePort store) {
        this.store = store;
    }

    @GetMapping("/audit/lineage")
    public LineageView lineage(@RequestParam String containerId,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                               Instant from,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                               Instant to) {
        return LineageView.from(store.readLineage(containerId, from, to));
    }
}
