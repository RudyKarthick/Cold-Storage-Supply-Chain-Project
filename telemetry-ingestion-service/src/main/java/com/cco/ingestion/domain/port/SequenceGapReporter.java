package com.cco.ingestion.domain.port;

import com.cco.ingestion.domain.model.SequenceGap;

public interface SequenceGapReporter {

    void report(SequenceGap gap);
}
