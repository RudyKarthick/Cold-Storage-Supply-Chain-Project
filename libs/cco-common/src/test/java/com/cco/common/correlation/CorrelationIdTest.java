package com.cco.common.correlation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CorrelationIdTest {

    @Test
    void generatedIdsAreValidAndHeaderNameIsStable() {
        String id = CorrelationId.generate();

        assertThat(CorrelationId.HEADER).isEqualTo("X-Correlation-ID");
        assertThat(CorrelationId.isValid(id)).isTrue();
    }

    @Test
    void validatesExpectedSafeIdsOnly() {
        assertThat(CorrelationId.isValid("trace-1234")).isTrue();
        assertThat(CorrelationId.isValid("abc_1234:xyz")).isTrue();
        assertThat(CorrelationId.isValid("short")).isFalse();
        assertThat(CorrelationId.isValid("bad value with spaces")).isFalse();
        assertThat(CorrelationId.isValid(null)).isFalse();
    }

    @Test
    void existingOrNewPreservesValidIdAndReplacesInvalidId() {
        assertThat(CorrelationId.existingOrNew("trace-1234")).isEqualTo("trace-1234");
        assertThat(CorrelationId.existingOrNew("bad")).isNotEqualTo("bad");
        assertThatThrownBy(() -> CorrelationId.requireValid("bad"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
