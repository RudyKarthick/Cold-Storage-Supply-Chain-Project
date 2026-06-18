package com.cco.ingestion.service;

import com.cco.ingestion.domain.model.GeoPoint;
import com.cco.ingestion.domain.model.Reading;
import com.cco.ingestion.domain.model.TemperatureUnit;
import com.cco.ingestion.domain.service.ReorderingService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReorderingServiceTest {

    private final ReorderingService service = new ReorderingService();

    @Test
    void outOfOrderReadingsAreSortedByDeviceTimestamp() {
        var t1 = Instant.parse("2026-06-11T10:00:00Z");
        var t2 = Instant.parse("2026-06-11T10:00:10Z");
        var t3 = Instant.parse("2026-06-11T10:00:20Z");

        var r1 = reading("d1", t1);
        var r2 = reading("d1", t2);
        var r3 = reading("d1", t3);

        var result = service.reorder(List.of(r3, r1, r2));

        assertThat(result).extracting(Reading::deviceTimestamp).containsExactly(t1, t2, t3);
    }

    private Reading reading(String deviceId, Instant ts) {
        return new Reading(deviceId, "c1", 1L, ts, 4.0, TemperatureUnit.CELSIUS,
                80.0, new GeoPoint(25.76, -80.19), false, 3.7);
    }
}
