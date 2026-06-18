package com.cco.ingestion.domain.port;

import com.cco.ingestion.domain.model.CanonicalReading;

public interface ReadingStorePort {

    void save(CanonicalReading reading);
}
