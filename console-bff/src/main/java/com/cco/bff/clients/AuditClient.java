package com.cco.bff.clients;

import com.cco.common.time.TimeWindow;
import com.fasterxml.jackson.databind.JsonNode;

public interface AuditClient {
    JsonNode lineage(String containerId, TimeWindow window);
}
