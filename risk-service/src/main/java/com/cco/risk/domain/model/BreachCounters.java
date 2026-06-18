package com.cco.risk.domain.model;

public class BreachCounters {

    private int warningBreachCount;
    private int criticalBreachCount;
    private int recoveryCount;

    public BreachCounters() {
        this(0, 0, 0);
    }

    public BreachCounters(int warningBreachCount, int criticalBreachCount, int recoveryCount) {
        this.warningBreachCount = Math.max(0, warningBreachCount);
        this.criticalBreachCount = Math.max(0, criticalBreachCount);
        this.recoveryCount = Math.max(0, recoveryCount);
    }

    public int warningBreachCount() {
        return warningBreachCount;
    }

    public int criticalBreachCount() {
        return criticalBreachCount;
    }

    public int recoveryCount() {
        return recoveryCount;
    }

    public void recordWarningBreach() {
        warningBreachCount++;
        criticalBreachCount = 0;
        recoveryCount = 0;
    }

    public void recordCriticalBreach() {
        criticalBreachCount++;
        warningBreachCount++;
        recoveryCount = 0;
    }

    public void recordRecoveryReading() {
        recoveryCount++;
        warningBreachCount = 0;
        criticalBreachCount = 0;
    }

    public void resetAfterTransition() {
        warningBreachCount = 0;
        criticalBreachCount = 0;
        recoveryCount = 0;
    }
}
