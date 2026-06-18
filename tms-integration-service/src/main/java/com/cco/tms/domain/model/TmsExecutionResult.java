package com.cco.tms.domain.model;

import java.util.Map;

public record TmsExecutionResult(
        boolean accepted,
        String tmsReference,
        String reason,
        Map<String, Object> details
) {
    public static TmsExecutionResult accepted(String tmsReference, Map<String, Object> details) {
        return new TmsExecutionResult(true, tmsReference, "executed by carrier TMS", details);
    }
}
