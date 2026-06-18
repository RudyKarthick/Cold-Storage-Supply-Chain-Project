package com.cco.ingestion.messaging.out;

import com.cco.ingestion.domain.model.SequenceGap;
import com.cco.ingestion.domain.port.SequenceGapReporter;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class MetricSequenceGapReporter implements SequenceGapReporter {

    private static final Logger log = LoggerFactory.getLogger(MetricSequenceGapReporter.class);

    private final MeterRegistry meterRegistry;

    public MetricSequenceGapReporter(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @Override
    public void report(SequenceGap gap) {
        meterRegistry.counter("telemetry.sequence.gap",
                "device_id", gap.deviceId()).increment(gap.missingCount());
        log.warn("Detected telemetry sequence gap: deviceId={}, expected={}, observed={}, missing={}",
                gap.deviceId(), gap.expectedSequenceNumber(), gap.observedSequenceNumber(), gap.missingCount());
    }
}
