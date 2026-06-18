package com.cco.audit.api.dto;

import com.cco.audit.domain.model.ChainVerificationResult;

public record ChainStatus(boolean intact, Long firstBrokenSequence) {

    public static ChainStatus from(ChainVerificationResult result) {
        return new ChainStatus(result.intact(), result.firstBrokenSequence());
    }
}
