package com.cco.risk.domain.service;

import com.cco.risk.config.RiskProperties;
import com.cco.risk.domain.model.BreachCounters;
import com.cco.risk.domain.model.DecisionExplanation;
import com.cco.risk.domain.model.RiskLevel;
import com.cco.risk.domain.model.RiskState;
import com.cco.risk.domain.model.RulPrediction;
import com.cco.risk.domain.model.TransitionReason;

import java.util.List;

public class RiskExplanationBuilder {

    public DecisionExplanation build(RiskState currentState,
                                     RiskLevel target,
                                     TransitionReason reason,
                                     RulPrediction prediction,
                                     BreachCounters counters,
                                     RiskProperties properties,
                                     double effectiveWarningThreshold) {
        double uncertaintyWidth = prediction.upperBoundHours() - prediction.lowerBoundHours();
        String summary = switch (reason) {
            case RUL_BREACH -> "%s -> %s because RUL %.1fh crossed the deterministic threshold and breach counter reached policy."
                    .formatted(currentState.level(), target, prediction.pointEstimateHours());
            case UNCERTAINTY_BREACH -> "%s -> %s because the RUL uncertainty band %.1fh widened the warning threshold to %.1fh."
                    .formatted(currentState.level(), target, uncertaintyWidth, effectiveWarningThreshold);
            case RECOVERY -> "%s -> %s because RUL %.1fh stayed above the warning threshold for the required recovery count."
                    .formatted(currentState.level(), target, prediction.pointEstimateHours());
            case TELEMETRY_LOST -> "Transition caused by telemetry-loss alert.";
            case MANUAL -> "Transition caused manually.";
        };

        return new DecisionExplanation(
                summary,
                List.of(
                        new DecisionExplanation.TriggeredThreshold(
                                "RISK-CRITICAL-RUL",
                                "critical_threshold_hours",
                                prediction.pointEstimateHours(),
                                properties.getCriticalThresholdHours(),
                                "<",
                                prediction.pointEstimateHours() < properties.getCriticalThresholdHours()
                        ),
                        new DecisionExplanation.TriggeredThreshold(
                                "RISK-WARNING-RUL",
                                "warning_threshold_hours",
                                prediction.pointEstimateHours(),
                                effectiveWarningThreshold,
                                "<",
                                prediction.pointEstimateHours() < effectiveWarningThreshold
                        ),
                        new DecisionExplanation.TriggeredThreshold(
                                "RISK-UNCERTAINTY-WIDENING",
                                "uncertainty_width_hours",
                                uncertaintyWidth,
                                properties.getUncertaintyThresholdHours(),
                                ">",
                                uncertaintyWidth > properties.getUncertaintyThresholdHours()
                        ),
                        new DecisionExplanation.TriggeredThreshold(
                                "RISK-HYSTERESIS-BREACH-COUNT",
                                "required_breach_count",
                                Math.max(counters.warningBreachCount(), counters.criticalBreachCount()),
                                properties.getRequiredBreachCount(),
                                ">=",
                                Math.max(counters.warningBreachCount(), counters.criticalBreachCount())
                                        >= properties.getRequiredBreachCount()
                        ),
                        new DecisionExplanation.TriggeredThreshold(
                                "RISK-HYSTERESIS-RECOVERY-COUNT",
                                "required_recovery_count",
                                counters.recoveryCount(),
                                properties.getRequiredRecoveryCount(),
                                ">=",
                                counters.recoveryCount() >= properties.getRequiredRecoveryCount()
                        )
                ),
                List.of(
                        new DecisionExplanation.ContributingMeasurement("point_estimate_hours", prediction.pointEstimateHours(), "hours"),
                        new DecisionExplanation.ContributingMeasurement("lower_bound_hours", prediction.lowerBoundHours(), "hours"),
                        new DecisionExplanation.ContributingMeasurement("upper_bound_hours", prediction.upperBoundHours(), "hours"),
                        new DecisionExplanation.ContributingMeasurement("confidence", prediction.confidence(), "ratio"),
                        new DecisionExplanation.ContributingMeasurement("warning_breach_count", counters.warningBreachCount(), "count"),
                        new DecisionExplanation.ContributingMeasurement("critical_breach_count", counters.criticalBreachCount(), "count"),
                        new DecisionExplanation.ContributingMeasurement("recovery_count", counters.recoveryCount(), "count")
                ),
                "RUL confidence propagated from prediction; risk transition uses deterministic thresholds and counters",
                null,
                List.of("RISK-EVAL-THRESHOLD", "RISK-EVAL-HYSTERESIS", "RISK-EVAL-UNCERTAINTY")
        );
    }
}
