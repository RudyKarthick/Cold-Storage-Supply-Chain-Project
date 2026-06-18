package com.cco.tms.domain.model;

public record ValidationResult(boolean allowed, String reason, ActionType actionType) {

    public static ValidationResult allow(ActionType actionType) {
        return new ValidationResult(true, "allowed", actionType);
    }

    public static ValidationResult reject(String reason) {
        return new ValidationResult(false, reason, null);
    }
}
