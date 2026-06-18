package com.cco.ingestion.domain.port;

import com.cco.ingestion.domain.model.DeviceKey;

public interface DeduplicationPort {

    /**
     * Returns true if this key is a duplicate within the sliding dedup window (FR-ING-04).
     */
    boolean isDuplicate(DeviceKey key);

    void markSeen(DeviceKey key);
}
