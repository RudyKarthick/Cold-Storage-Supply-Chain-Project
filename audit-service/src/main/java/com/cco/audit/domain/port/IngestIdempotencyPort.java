package com.cco.audit.domain.port;

public interface IngestIdempotencyPort {

    boolean seen(String sourceEventId);
}
