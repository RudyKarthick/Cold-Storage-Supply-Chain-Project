package com.cco.tms.domain.service;

import com.cco.tms.domain.model.ActionType;
import com.cco.tms.domain.model.ProposedAction;
import com.cco.tms.domain.model.ValidationResult;
import org.springframework.stereotype.Service;

@Service
public class ActionValidator {

    public ValidationResult validate(ProposedAction action) {
        if (blank(action.idempotencyKey())) {
            return ValidationResult.reject("idempotency key is required");
        }
        if (blank(action.actionId())) {
            return ValidationResult.reject("action id is required");
        }
        if (blank(action.containerId())) {
            return ValidationResult.reject("container id is required");
        }

        return ActionType.from(action.rawActionType())
                .map(type -> validateTypeSpecificRules(type, action))
                .orElseGet(() -> ValidationResult.reject("action type is not allowlisted: " + action.rawActionType()));
    }

    private ValidationResult validateTypeSpecificRules(ActionType type, ProposedAction action) {
        if (type == ActionType.ROLLBACK_EXPEDITE) {
            return ValidationResult.allow(type);
        }

        if (action.currentPriority() == null || action.requestedPriority() == null) {
            return ValidationResult.reject("expedite requires current and requested priority");
        }
        if (action.requestedPriority() >= action.currentPriority()) {
            return ValidationResult.reject("expedite must raise priority");
        }
        if (!blank(action.destination())) {
            return ValidationResult.reject("expedite cannot change destination");
        }
        return ValidationResult.allow(type);
    }

    private boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
