package com.cco.feature.streams;

import com.cco.feature.domain.model.ValidatedReading;
import org.springframework.stereotype.Component;

@Component
public class TelemetryKeyMapper {

    public String batchKey(ValidatedReading reading) {
        if (reading.batchId() != null && !reading.batchId().isBlank()) {
            return reading.batchId();
        }
        return reading.containerId();
    }
}
