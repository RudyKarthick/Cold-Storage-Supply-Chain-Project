package com.cco.risk.domain.service;

import com.cco.risk.config.RiskProperties;
import com.cco.risk.domain.model.BreachCounters;
import com.cco.risk.domain.model.RiskLevel;
import com.cco.risk.domain.model.RiskState;
import com.cco.risk.domain.model.RiskTransition;
import com.cco.risk.domain.model.RulPrediction;
import com.cco.risk.domain.model.TransitionReason;

import java.util.Optional;

public class RiskEvaluator {

    private final RiskExplanationBuilder explanationBuilder = new RiskExplanationBuilder();

    public Optional<RiskTransition> evaluate(RiskState currentState,
                                             RulPrediction prediction,
                                             BreachCounters counters,
                                             RiskProperties thresholds) {
        double warningThreshold = effectiveWarningThreshold(prediction, thresholds);
        TransitionReason breachReason = warningThreshold > thresholds.getWarningThresholdHours()
                ? TransitionReason.UNCERTAINTY_BREACH
                : TransitionReason.RUL_BREACH;

        RiskLevel target = currentState.level();
        TransitionReason reason = breachReason;

        if (prediction.pointEstimateHours() < thresholds.getCriticalThresholdHours()) {
            counters.recordCriticalBreach();
            if (counters.criticalBreachCount() >= thresholds.getRequiredBreachCount()) {
                target = RiskLevel.CRITICAL;
            }
        } else if (prediction.pointEstimateHours() < warningThreshold) {
            counters.recordWarningBreach();
            if (counters.warningBreachCount() >= thresholds.getRequiredBreachCount()) {
                target = RiskLevel.WARNING;
            }
        } else {
            counters.recordRecoveryReading();
            reason = TransitionReason.RECOVERY;
            if (counters.recoveryCount() >= thresholds.getRequiredRecoveryCount()) {
                target = switch (currentState.level()) {
                    case CRITICAL -> RiskLevel.WARNING;
                    case WARNING -> RiskLevel.SAFE;
                    case SAFE -> RiskLevel.SAFE;
                };
            }
        }

        if (target == currentState.level()) {
            return Optional.empty();
        }

        var explanation = explanationBuilder.build(
                currentState,
                target,
                reason,
                prediction,
                counters,
                thresholds,
                warningThreshold
        );
        counters.resetAfterTransition();
        return Optional.of(RiskTransition.of(
                currentState.containerId(),
                currentState.level(),
                target,
                reason,
                prediction.predictedAt(),
                prediction.predictionId(),
                explanation
        ));
    }

    private double effectiveWarningThreshold(RulPrediction prediction, RiskProperties thresholds) {
        double bandWidth = prediction.upperBoundHours() - prediction.lowerBoundHours();
        if (bandWidth > thresholds.getUncertaintyThresholdHours()) {
            return thresholds.getWarningThresholdHours() * thresholds.getUncertaintyEarlyFactor();
        }
        return thresholds.getWarningThresholdHours();
    }
}
