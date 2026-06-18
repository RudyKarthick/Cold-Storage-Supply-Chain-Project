package com.cco.deviceregistry.domain.model;

import java.time.Instant;

public record DeviceCertificate(
        String certificateId,
        String deviceId,
        String subject,
        Instant issuedAt,
        Instant expiresAt,
        boolean revoked
) {
    // TODO SEC-IOT-01, SEC-PLAT-01: track certificate metadata without storing private key material.
}
