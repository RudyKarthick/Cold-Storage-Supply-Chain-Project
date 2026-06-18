package com.cco.ingestion.domain.port;

import com.cco.ingestion.domain.model.ProcessingStatus;
import com.cco.ingestion.domain.model.QuarantineReason;
import com.cco.ingestion.domain.model.RawTelemetryArchive;

public interface RawTelemetryArchivePort {

    RawTelemetryArchive create(RawTelemetryArchive archive);

    void updateStatus(long archiveId, ProcessingStatus status, QuarantineReason quarantineReason);
}
