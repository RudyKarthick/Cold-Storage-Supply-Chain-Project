package com.cco.agent.domain.model;

public enum CargoSensitivity {
    STANDARD,
    PERISHABLE,
    PHARMA;

    public static CargoSensitivity from(GroundingContext groundingContext) {
        if (groundingContext == null || groundingContext.chunks() == null || groundingContext.chunks().isEmpty()) {
            return STANDARD;
        }
        String joined = groundingContext.chunks().stream()
                .map(GroundingContext.GroundingChunk::text)
                .filter(text -> text != null)
                .map(String::toLowerCase)
                .reduce("", (left, right) -> left + " " + right);
        if (joined.contains("insulin") || joined.contains("vaccine") || joined.contains("pharma")) {
            return PHARMA;
        }
        if (joined.contains("salmon") || joined.contains("shrimp") || joined.contains("avocado")
                || joined.contains("mango") || joined.contains("perishable")) {
            return PERISHABLE;
        }
        return STANDARD;
    }
}
