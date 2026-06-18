package com.cco.deviceregistry.domain.port;

import java.time.Instant;

public interface LivenessClockPort {

    Instant now();

    // TODO EC-SEN-01: keep watchdog time deterministic in unit tests.
}
