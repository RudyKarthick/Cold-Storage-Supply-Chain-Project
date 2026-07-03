package com.cco.bff.service.context;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;

public record ContextSection(
        String name,
        ContextStatus status,
        JsonNode data,
        List<String> missingContext,
        List<String> warnings,
        boolean fixtureBacked,
        boolean productionData,
        Instant retrievedAt
) {
    public ContextSection {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("context section name is required");
        }
        if (status == null) {
            throw new IllegalArgumentException("context section status is required");
        }
        missingContext = List.copyOf(missingContext == null ? List.of() : missingContext);
        warnings = List.copyOf(warnings == null ? List.of() : warnings);
    }

    public static ContextSection available(String name, JsonNode data, Instant retrievedAt) {
        return new ContextSection(
                name,
                ContextStatus.AVAILABLE,
                data,
                List.of(),
                warningsFrom(data),
                fixtureBacked(data),
                productionData(data),
                retrievedAt
        );
    }

    public static ContextSection notRequested(String name) {
        return new ContextSection(name, ContextStatus.NOT_REQUESTED, null, List.of(name), List.of(), false, false, null);
    }

    public static ContextSection unavailable(String name, String reason) {
        return new ContextSection(name, ContextStatus.UNAVAILABLE, null, List.of(name), List.of(reason), false, false, null);
    }

    private static boolean fixtureBacked(JsonNode data) {
        if (data == null || data.isNull()) {
            return false;
        }
        if (data.path("metadata").path("fixtureBacked").asBoolean(false)) {
            return true;
        }
        if (data.isObject() || data.isArray()) {
            for (JsonNode child : data) {
                if (fixtureBacked(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean productionData(JsonNode data) {
        if (data == null || data.isNull()) {
            return false;
        }
        if (data.path("metadata").path("productionData").asBoolean(false)) {
            return true;
        }
        if (data.isObject() || data.isArray()) {
            for (JsonNode child : data) {
                if (productionData(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static List<String> warningsFrom(JsonNode data) {
        if (data == null) {
            return List.of();
        }
        java.util.ArrayList<String> warnings = new java.util.ArrayList<>();
        collectWarnings(data, warnings);
        return warnings.stream().distinct().toList();
    }

    private static void collectWarnings(JsonNode data, java.util.List<String> warnings) {
        if (data == null || data.isNull()) {
            return;
        }
        String warning = data.path("metadata").path("warning").asText("");
        if (!warning.isBlank()) {
            warnings.add(warning);
        }
        if (data.isObject() || data.isArray()) {
            for (JsonNode child : data) {
                collectWarnings(child, warnings);
            }
        }
    }
}
