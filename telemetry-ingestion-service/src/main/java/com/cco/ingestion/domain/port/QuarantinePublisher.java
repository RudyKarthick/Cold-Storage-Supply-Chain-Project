package com.cco.ingestion.domain.port;

import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.domain.model.Reading;

public interface QuarantinePublisher {

    void publish(Reading original, QuarantineReason reason);

    default void publishRaw(Object original, QuarantineReason reason) {
        publish(null, reason);
    }
}
