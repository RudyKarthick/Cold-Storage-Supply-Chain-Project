package com.cco.deviceregistry.scheduling;

import com.cco.deviceregistry.domain.service.LivenessWatchdogService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class LivenessScheduler {

    private final LivenessWatchdogService livenessWatchdogService;

    public LivenessScheduler(LivenessWatchdogService livenessWatchdogService) {
        this.livenessWatchdogService = livenessWatchdogService;
    }

    @Scheduled(fixedDelayString = "${cco.device-registry.watchdog-fixed-delay:30s}")
    public void run() {
        // TODO EC-SEN-01, OBS-METRIC-01: trigger periodic telemetry-lost detection.
        livenessWatchdogService.runWatchdog();
    }
}
