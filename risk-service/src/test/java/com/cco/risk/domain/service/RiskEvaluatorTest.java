package com.cco.risk.domain.service;

import com.cco.risk.config.RiskProperties;
import com.cco.risk.domain.model.BreachCounters;
import com.cco.risk.domain.model.RiskLevel;
import com.cco.risk.domain.model.RiskState;
import com.cco.risk.domain.model.RulPrediction;
import com.cco.risk.domain.model.TransitionReason;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class RiskEvaluatorTest {

    private final RiskEvaluator evaluator = new RiskEvaluator();
    private final RiskProperties properties = new RiskProperties();

    @Test
    void singleBreachDoesNotTriggerWarning() {
        BreachCounters counters = new BreachCounters();

        var transition = evaluator.evaluate(
                state(RiskLevel.SAFE),
                prediction("p1", 20.0, 18.0, 22.0),
                counters,
                properties);

        assertThat(transition).isEmpty();
        assertThat(counters.warningBreachCount()).isEqualTo(1);
    }

    @Test
    void consecutiveBreachesTriggerWarning() {
        BreachCounters counters = new BreachCounters();
        evaluator.evaluate(state(RiskLevel.SAFE), prediction("p1", 20.0, 18.0, 22.0), counters, properties);
        evaluator.evaluate(state(RiskLevel.SAFE), prediction("p2", 20.0, 18.0, 22.0), counters, properties);

        var transition = evaluator.evaluate(
                state(RiskLevel.SAFE),
                prediction("p3", 20.0, 18.0, 22.0),
                counters,
                properties);

        assertThat(transition).isPresent();
        assertThat(transition.get().from()).isEqualTo(RiskLevel.SAFE);
        assertThat(transition.get().to()).isEqualTo(RiskLevel.WARNING);
        assertThat(transition.get().reason()).isEqualTo(TransitionReason.RUL_BREACH);
        assertThat(transition.get().explanation()).isNotNull();
        assertThat(transition.get().explanation().summary()).contains("SAFE -> WARNING");
        assertThat(transition.get().explanation().ruleIds()).contains("RISK-EVAL-HYSTERESIS");
        assertThat(transition.get().explanation().triggeredThresholds())
                .anySatisfy(threshold -> {
                    assertThat(threshold.ruleId()).isEqualTo("RISK-HYSTERESIS-BREACH-COUNT");
                    assertThat(threshold.triggered()).isTrue();
                });
    }

    @Test
    void wideUncertaintyBandTriggersWarningEarlierThanNarrowBand() {
        BreachCounters narrowCounters = new BreachCounters();
        BreachCounters wideCounters = new BreachCounters();

        for (int i = 0; i < properties.getRequiredBreachCount(); i++) {
            evaluator.evaluate(
                    state(RiskLevel.SAFE),
                    prediction("n" + i, 30.0, 29.0, 31.0),
                    narrowCounters,
                    properties);
        }

        var wideTransition = java.util.Optional.<com.cco.risk.domain.model.RiskTransition>empty();
        for (int i = 0; i < properties.getRequiredBreachCount(); i++) {
            wideTransition = evaluator.evaluate(
                    state(RiskLevel.SAFE),
                    prediction("w" + i, 30.0, 20.0, 40.0),
                    wideCounters,
                    properties);
        }

        assertThat(narrowCounters.warningBreachCount()).isZero();
        assertThat(wideTransition).isPresent();
        assertThat(wideTransition.get().reason()).isEqualTo(TransitionReason.UNCERTAINTY_BREACH);
        assertThat(wideTransition.get().explanation().triggeredThresholds())
                .anySatisfy(threshold -> {
                    assertThat(threshold.ruleId()).isEqualTo("RISK-UNCERTAINTY-WIDENING");
                    assertThat(threshold.triggered()).isTrue();
                });
    }

    @Test
    void alreadyCriticalAndAnotherCriticalReadingEmitsNothing() {
        BreachCounters counters = new BreachCounters(0, 2, 0);

        var transition = evaluator.evaluate(
                state(RiskLevel.CRITICAL),
                prediction("p-critical", 2.0, 1.0, 3.0),
                counters,
                properties);

        assertThat(transition).isEmpty();
    }

    @Test
    void warningEscalatesToCriticalAfterConsecutiveCriticalBreaches() {
        BreachCounters counters = new BreachCounters();
        java.util.Optional<com.cco.risk.domain.model.RiskTransition> transition = java.util.Optional.empty();

        for (int i = 0; i < properties.getRequiredBreachCount(); i++) {
            transition = evaluator.evaluate(
                    state(RiskLevel.WARNING),
                    prediction("critical-from-warning-" + i, 2.0, 1.0, 3.0),
                    counters,
                    properties);
        }

        assertThat(transition).isPresent();
        assertThat(transition.get().from()).isEqualTo(RiskLevel.WARNING);
        assertThat(transition.get().to()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(transition.get().reason()).isEqualTo(TransitionReason.RUL_BREACH);
    }

    @Test
    void warningPersistsAndDoesNotRegressWhenStuckInWarningBand() {
        BreachCounters counters = new BreachCounters();

        for (int i = 0; i < properties.getRequiredBreachCount(); i++) {
            var transition = evaluator.evaluate(
                    state(RiskLevel.WARNING),
                    prediction("warning-band-" + i, 20.0, 18.0, 22.0),
                    counters,
                    properties);

            assertThat(transition).isEmpty();
        }

        assertThat(counters.warningBreachCount()).isEqualTo(properties.getRequiredBreachCount());
        assertThat(counters.recoveryCount()).isZero();
        assertThat(counters.criticalBreachCount()).isZero();
    }

    @Test
    void recoveryRequiresConsecutiveInRangeReadings() {
        BreachCounters counters = new BreachCounters();
        java.util.Optional<com.cco.risk.domain.model.RiskTransition> transition = java.util.Optional.empty();

        for (int i = 0; i < properties.getRequiredRecoveryCount(); i++) {
            transition = evaluator.evaluate(
                    state(RiskLevel.CRITICAL),
                    prediction("r" + i, 80.0, 78.0, 82.0),
                    counters,
                    properties);
        }

        assertThat(transition).isPresent();
        assertThat(transition.get().from()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(transition.get().to()).isEqualTo(RiskLevel.WARNING);
        assertThat(transition.get().reason()).isEqualTo(TransitionReason.RECOVERY);
        assertThat(transition.get().explanation().summary()).contains("CRITICAL -> WARNING");
        assertThat(transition.get().explanation().triggeredThresholds())
                .anySatisfy(threshold -> {
                    assertThat(threshold.ruleId()).isEqualTo("RISK-HYSTERESIS-RECOVERY-COUNT");
                    assertThat(threshold.triggered()).isTrue();
                });
    }

    @Test
    void recoveryBeforeRequiredCountStaysCritical() {
        BreachCounters counters = new BreachCounters();

        for (int i = 0; i < properties.getRequiredRecoveryCount() - 1; i++) {
            var transition = evaluator.evaluate(
                    state(RiskLevel.CRITICAL),
                    prediction("r" + i, 80.0, 78.0, 82.0),
                    counters,
                    properties);
            assertThat(transition).isEmpty();
        }

        assertThat(counters.recoveryCount()).isEqualTo(properties.getRequiredRecoveryCount() - 1);
    }

    private RiskState state(RiskLevel level) {
        return new RiskState("container-risk-test", level, null, Instant.parse("2026-06-12T00:00:00Z"));
    }

    private RulPrediction prediction(String id, double point, double lower, double upper) {
        return new RulPrediction(
                id,
                "container-risk-test",
                "batch-risk-test",
                point,
                lower,
                upper,
                0.8,
                "test-model",
                Instant.parse("2026-06-12T00:00:00Z")
        );
    }
}
