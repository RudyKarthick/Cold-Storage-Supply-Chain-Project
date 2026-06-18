package com.cco.deviceregistry.scheduling;

import com.cco.deviceregistry.domain.port.LivenessClockPort;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class SystemLivenessClock implements LivenessClockPort {

    @Override
    public Instant now() {
        return Instant.now();
    }
}
