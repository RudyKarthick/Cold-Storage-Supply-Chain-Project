package com.cco.tms.domain.model;

import java.util.Locale;
import java.util.Optional;

public enum ActionType {
    EXPEDITE,
    ROLLBACK_EXPEDITE;

    public static Optional<ActionType> from(String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(ActionType.valueOf(value.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
