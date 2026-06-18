package com.cco.audit.domain.model;

public record ChainVerificationResult(boolean intact, Long firstBrokenSequence) {

    public static ChainVerificationResult ok() {
        return new ChainVerificationResult(true, null);
    }

    public static ChainVerificationResult brokenAt(long sequenceNumber) {
        return new ChainVerificationResult(false, sequenceNumber);
    }
}
