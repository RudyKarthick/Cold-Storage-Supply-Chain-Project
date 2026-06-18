package com.cco.tms.api;

import com.cco.tms.domain.model.ActionOutcome;
import com.cco.tms.domain.port.ActionLedgerPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/actions")
public class ActionController {

    private final ActionLedgerPort actionLedger;

    public ActionController(ActionLedgerPort actionLedger) {
        this.actionLedger = actionLedger;
    }

    @GetMapping("/{idempotencyKey}")
    public ResponseEntity<ActionOutcome> getAction(@PathVariable String idempotencyKey) {
        return actionLedger.findByIdempotencyKey(idempotencyKey)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
