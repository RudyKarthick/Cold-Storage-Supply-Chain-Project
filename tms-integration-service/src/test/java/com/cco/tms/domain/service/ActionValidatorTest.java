package com.cco.tms.domain.service;

import com.cco.tms.domain.model.ActionType;
import com.cco.tms.domain.model.ProposedAction;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ActionValidatorTest {

    private final ActionValidator validator = new ActionValidator();

    @Test
    void allowsExpediteWhenPriorityIsRaisedAndDestinationUnchanged() {
        var result = validator.validate(action("EXPEDITE", 5, 2, null));

        assertThat(result.allowed()).isTrue();
        assertThat(result.actionType()).isEqualTo(ActionType.EXPEDITE);
    }

    @Test
    void rejectsDisallowedCancelAction() {
        var result = validator.validate(action("CANCEL", 5, 2, null));

        assertThat(result.allowed()).isFalse();
        assertThat(result.reason()).contains("not allowlisted");
    }

    @Test
    void rejectsExpediteThatDoesNotRaisePriority() {
        var result = validator.validate(action("EXPEDITE", 2, 5, null));

        assertThat(result.allowed()).isFalse();
        assertThat(result.reason()).contains("raise priority");
    }

    @Test
    void rejectsExpediteThatChangesDestination() {
        var result = validator.validate(action("EXPEDITE", 5, 2, "NEW-DC"));

        assertThat(result.allowed()).isFalse();
        assertThat(result.reason()).contains("destination");
    }

    @Test
    void allowsRollbackExpedite() {
        var result = validator.validate(action("ROLLBACK_EXPEDITE", null, null, null));

        assertThat(result.allowed()).isTrue();
        assertThat(result.actionType()).isEqualTo(ActionType.ROLLBACK_EXPEDITE);
    }

    private ProposedAction action(String type, Integer currentPriority, Integer requestedPriority, String destination) {
        return new ProposedAction(
                "act-1",
                "idem-1",
                "container-1",
                "carrier-1",
                type,
                currentPriority,
                requestedPriority,
                destination,
                "test",
                Instant.parse("2026-06-13T00:00:00Z"),
                Map.of()
        );
    }
}
