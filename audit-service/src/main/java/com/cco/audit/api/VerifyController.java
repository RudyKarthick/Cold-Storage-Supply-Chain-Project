package com.cco.audit.api;

import com.cco.audit.api.dto.ChainStatus;
import com.cco.audit.domain.service.VerificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class VerifyController {

    private final VerificationService verificationService;

    public VerifyController(VerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @GetMapping("/audit/verify")
    public ChainStatus verify() {
        return ChainStatus.from(verificationService.verify());
    }
}
