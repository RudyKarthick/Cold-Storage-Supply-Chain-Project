package com.cco.ingestion.persistence.timescale;

import com.cco.ingestion.domain.model.CanonicalReading;
import com.cco.ingestion.domain.port.ReadingStorePort;
import org.springframework.stereotype.Component;

@Component
public class TimescaleReadingStore implements ReadingStorePort {

    private final ReadingRepository repository;

    public TimescaleReadingStore(ReadingRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(CanonicalReading reading) {
        var entity = new ReadingEntity(
                reading.deviceId(), reading.containerId(), reading.sequenceNumber(),
                reading.deviceTimestamp(), reading.ingestedAt(),
                reading.temperatureCelsius(), reading.relativeHumidity(),
                reading.location().latitude(), reading.location().longitude(),
                reading.doorOpen(), reading.batteryVoltage()
        );
        repository.save(entity);
    }
}
